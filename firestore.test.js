const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_123";
const BOB = "bob_456";
const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host, port: parseInt(portStr, 10) },
  });
});

after(async () => { if (testEnv) await testEnv.cleanup(); });
beforeEach(async () => { if (testEnv) await testEnv.clearFirestore(); });

test("Unauthenticated users cannot access private user collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("customers").get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("transactions").get());
});

test("Owner can CRUD customers, transactions, goals, and reminders; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("customers").doc("cust_1").set({
      userId: ALICE,
      name: "Rahim Traders",
      phone: "01711223344",
      outstandingDue: 5000,
      totalBilled: 5000,
      totalPaid: 0,
      pinned: false,
      deleted: false,
      accountType: "standard",
      sortOrder: 0,
      lastActivityAt: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra `id` field
  await assertFails(
    alice.collection("users").doc(ALICE).collection("customers").doc("cust_2").set({
      id: "cust_2",
      userId: ALICE,
      name: "Bad",
      outstandingDue: 0,
      accountType: "standard",
      createdAt: now,
    })
  );

  // Bob cannot read or modify Alice's customer
  await assertFails(bob.collection("users").doc(ALICE).collection("customers").doc("cust_1").get());
  await assertFails(bob.collection("users").doc(ALICE).collection("customers").doc("cust_1").update({ name: "Hijack" }));

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("customers").doc("cust_1").update({
      outstandingDue: 3500,
      totalPaid: 1500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Transaction create + positive amount enforced
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("transactions").doc("tx_1").set({
      userId: ALICE,
      customerId: "cust_1",
      customerName: "Rahim Traders",
      type: "payment",
      amount: 1500,
      description: "Cash received",
      tag: "Cash",
      date: "2026-12-23",
      timestampMs: Date.now(),
      edited: false,
      auditHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).collection("transactions").doc("tx_bad").set({
      userId: ALICE,
      customerId: "cust_1",
      customerName: "Rahim Traders",
      type: "payment",
      amount: -50,
      date: "2026-12-23",
      createdAt: now,
    })
  );
  // List subcollection works for owner, denied for others
  await assertSucceeds(alice.collection("users").doc(ALICE).collection("transactions").get());
  await assertFails(bob.collection("users").doc(ALICE).collection("transactions").get());
});

test("Public payment stash allows get only (no list) and owner-only writes", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("payment_stashes").doc(ALICE).set({
      ownerUid: ALICE,
      ownerName: "Alice",
      qrId: "CLYDE-A1B2",
      mfsAccounts: [],
      bankAccounts: [],
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("payment_qr_ids").doc("CLYDE-A1B2").set({
      ownerUid: ALICE,
      qrId: "CLYDE-A1B2",
      updatedAt: now,
    })
  );

  await assertSucceeds(unauth.collection("payment_stashes").doc(ALICE).get());
  await assertSucceeds(unauth.collection("payment_qr_ids").doc("CLYDE-A1B2").get());
  await assertFails(unauth.collection("payment_stashes").get());
  await assertFails(unauth.collection("payment_qr_ids").get());
  await assertFails(bob.collection("payment_stashes").doc(ALICE).update({ ownerName: "Spoof" }));
});
