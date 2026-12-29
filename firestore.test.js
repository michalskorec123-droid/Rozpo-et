const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validCategoryPayload(overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    name: "Potraviny",
    type: "EXPENSE",
    iconKey: "shopping_cart",
    colorHex: "#16A34A",
    defaultCategory: true,
    sortOrder: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTransactionPayload(overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    type: "EXPENSE",
    amountCents: 2450,
    categoryId: "cat_potraviny",
    categoryName: "Potraviny",
    categoryColorHex: "#16A34A",
    categoryIconKey: "shopping_cart",
    note: "Nákup v supermarkete",
    dateKey: "2026-12-28",
    monthKey: "2026-12",
    year: 2026,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write categories or transactions", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/categories`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/categories/cat_1`).set(validCategoryPayload())
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/transactions/tx_1`).set(validTransactionPayload())
  );
});

test("Owner can list empty subcollections, create, update, and delete categories", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/categories`).get());

  await assertSucceeds(
    aliceDb
      .doc(`users/${ALICE_UID}/categories/cat_potraviny`)
      .set(validCategoryPayload())
  );

  // Partial update preserves immutable fields
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/categories/cat_potraviny`).update({
      name: "Jedlo a potraviny",
      colorHex: "#15803D",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable type change must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/categories/cat_potraviny`).update({
      type: "INCOME",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field must fail
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/categories/cat_ghost`)
      .set(validCategoryPayload({ id: "cat_ghost" }))
  );

  // Bad hex color must fail
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/categories/cat_badcolor`)
      .set(validCategoryPayload({ colorHex: "red" }))
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/categories/cat_potraviny`).delete()
  );
});

test("Owner can create, update, and delete expense and twice-monthly income transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/transactions`).get());

  // Expense without optional slot
  await assertSucceeds(
    aliceDb
      .doc(`users/${ALICE_UID}/transactions/tx_exp_1`)
      .set(validTransactionPayload())
  );

  // Income with HALF_1 slot and omitted note
  const incomePayload = validTransactionPayload({
    type: "INCOME",
    amountCents: 125000,
    categoryId: "cat_vyplata",
    categoryName: "Výplata",
    categoryColorHex: "#0F766E",
    categoryIconKey: "payments",
    slot: "HALF_1",
  });
  delete incomePayload.note;
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_inc_1`).set(incomePayload)
  );

  // Partial update on mutable fields succeeds
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_exp_1`).update({
      amountCents: 3100,
      note: "Upravená poznámka",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative/zero amount must fail
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/transactions/tx_zero`)
      .set(validTransactionPayload({ amountCents: 0 }))
  );

  // Invalid date format must fail
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/transactions/tx_baddate`)
      .set(validTransactionPayload({ dateKey: "28-12-2026" }))
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/transactions/tx_future`)
      .set(
        validTransactionPayload({
          createdAt: new Date(Date.now() + 60000),
          updatedAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Mutating createdAt must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_exp_1`).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Ghost @DocumentId field must fail
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/transactions/tx_id`)
      .set(validTransactionPayload({ id: "tx_id" }))
  );

  // Invalid slot must fail
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/transactions/tx_badslot`)
      .set(validTransactionPayload({ slot: "QUARTER_1" }))
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_exp_1`).delete()
  );
});

test("Cross-user access to categories and transactions is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .doc(`users/${BOB_UID}/categories/cat_bob`)
      .set(validCategoryPayload());
    await ctx
      .firestore()
      .doc(`users/${BOB_UID}/transactions/tx_bob`)
      .set(validTransactionPayload());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/categories`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/categories/cat_bob`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/categories/cat_bob`).update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/categories/cat_bob`).delete());

  await assertFails(aliceDb.collection(`users/${BOB_UID}/transactions`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/transactions/tx_bob`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/transactions/tx_bob`).update({
      amountCents: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/transactions/tx_bob`).delete());
});
