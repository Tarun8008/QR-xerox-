const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_123";
const CUSTOMER_UID = "customer_456";
const OTHER_UID = "other_789";
const ADMIN_EMAIL = "ktarun8009@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function makeShopPayload(ownerUid, status = "PENDING") {
  const now = pastDate(10000);
  return {
    ownerUid,
    ownerName: "Aarav Sharma",
    shopName: "Campus Print Studio",
    slug: "campus-print-studio",
    qrCodeToken: "qrx_token_abcdef",
    address: "12 MG Road, Opposite Engineering Gate",
    city: "Bengaluru",
    pinCode: "560001",
    description: "Fast B&W and colour printing with spiral binding.",
    collectionInstructions: "Show your Order ID at Counter 2.",
    status,
    bwSingleRate: 2.0,
    colorSingleRate: 10.0,
    bwDoubleRate: 3.0,
    colorDoubleRate: 18.0,
    a3Multiplier: 2.0,
    legalMultiplier: 1.5,
    staplingRate: 5.0,
    spiralBindingRate: 35.0,
    laminationRate: 25.0,
    services: ["BW", "COLOR", "DOUBLE_SIDED", "STAPLING", "SPIRAL_BINDING"],
    paperSizes: ["A4", "A3", "LEGAL"],
    maxUploadMb: 50,
    retentionHours: 48,
    createdAt: now,
    updatedAt: now,
  };
}

function makeOrderPayload(shopId, shopOwnerUid, customerUid) {
  const now = pastDate(5000);
  return {
    orderCode: "QRX-2026-1001",
    trackingToken: "tok_9f8e7d6c5b4a",
    shopId,
    shopName: "Campus Print Studio",
    shopAddress: "12 MG Road",
    shopOwnerUid,
    customerUid,
    customerName: "Priya Verma",
    status: "PENDING",
    colorMode: "BW",
    printSides: "DOUBLE",
    paperSize: "A4",
    stapling: true,
    spiralBinding: false,
    lamination: false,
    instructions: "Print neatly.",
    fileSummaries: [
      "Assignment.pdf|20p|2x|40pp|20sh|actual",
    ],
    totalPages: 20,
    totalPrintablePages: 40,
    totalPhysicalSheets: 20,
    estimatedAmount: 65.0,
    finalAmount: 65.0,
    paymentStatus: "UNPAID",
    paymentMethod: "PAY_AT_SHOP",
    retentionHours: 48,
    documentsPurged: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users are denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("orders").where("customerUid", "==", CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("shops").doc("shop_1").set(makeShopPayload(OWNER_UID)));
});

test("Shop owner creates PENDING shop; cannot self-activate; PII isolated", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertSucceeds(ownerDb.collection("shops").doc("shop_1").set(makeShopPayload(OWNER_UID, "PENDING")));
  await assertFails(ownerDb.collection("shops").doc("shop_2").set(makeShopPayload(OWNER_UID, "ACTIVE")));

  // Private info write & isolation
  await assertSucceeds(
    ownerDb.collection("shops").doc("shop_1").collection("private").doc("info").set({
      ownerUid: OWNER_UID,
      privateMobile: "+919876543210",
      ownerEmail: "owner@example.com",
      updatedAt: pastDate(1000),
    })
  );

  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(otherDb.collection("shops").doc("shop_1").collection("private").doc("info").get());
  await assertFails(otherDb.collection("shops").doc("shop_1").get()); // Not active yet
});

test("Admin with verified email can approve shop; spoofed unverified email denied", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertSucceeds(ownerDb.collection("shops").doc("shop_1").set(makeShopPayload(OWNER_UID, "PENDING")));

  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(
    spoofDb.collection("shops").doc("shop_1").update({
      status: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );

  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(
    adminDb.collection("shops").doc("shop_1").update({
      status: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );

  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  await assertSucceeds(customerDb.collection("shops").where("status", "==", "ACTIVE").get());
  await assertFails(customerDb.collection("shops").get()); // Unfiltered query rejected
});

test("Order isolation, status updates, terminal locking, and retention purge", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shops").doc("shop_1").set(makeShopPayload(OWNER_UID, "ACTIVE"));
  });

  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    customerDb.collection("orders").doc("ord_1").set(makeOrderPayload("shop_1", OWNER_UID, CUSTOMER_UID))
  );

  // Other user cannot read or list
  await assertFails(otherDb.collection("orders").doc("ord_1").get());
  await assertFails(otherDb.collection("orders").get());

  // Customer and owner filtered queries succeed
  await assertSucceeds(customerDb.collection("orders").where("customerUid", "==", CUSTOMER_UID).get());
  await assertSucceeds(ownerDb.collection("orders").where("shopOwnerUid", "==", OWNER_UID).get());

  // Owner updates order to COMPLETED and marks paid at counter
  await assertSucceeds(
    ownerDb.collection("orders").doc("ord_1").update({
      status: "COMPLETED",
      finalAmount: 60.0,
      paymentStatus: "PAID_AT_COUNTER",
      internalNotes: "Collected at Counter 2",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: owner cannot change status/amount again after COMPLETED
  await assertFails(
    ownerDb.collection("orders").doc("ord_1").update({
      status: "PENDING",
      updatedAt: pastDate(500),
    })
  );

  // Retention purge allowed after COMPLETED
  await assertSucceeds(
    ownerDb.collection("orders").doc("ord_1").update({
      documentsPurged: true,
      updatedAt: pastDate(200),
    })
  );
});

test("Audit logs are append-only and shadow fields are rejected", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertSucceeds(
    ownerDb.collection("audit_logs").doc("log_1").set({
      actorUid: OWNER_UID,
      action: "SHOP_CREATED",
      targetType: "SHOP",
      targetId: "shop_1",
      details: "Created new shop.",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(ownerDb.collection("audit_logs").doc("log_1").update({ action: "TAMPERED" }));
  await assertFails(ownerDb.collection("audit_logs").doc("log_1").delete());

  // Ghost field rejection
  const ghostShop = makeShopPayload(OWNER_UID, "PENDING");
  ghostShop.isVerified = true;
  await assertFails(ownerDb.collection("shops").doc("shop_ghost").set(ghostShop));
});
