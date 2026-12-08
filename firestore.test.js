const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "owner_admin_uid";
const ADMIN_EMAIL = "aayanans08@gmail.com";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminDb() {
  return testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
}

function unverifiedAdminDb() {
  return testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
}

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

test("Unauthenticated users are blocked from all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("products").get());
  await assertFails(unauth.collection("categories").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofed = unverifiedAdminDb();
  await assertFails(
    spoofed.collection("categories").doc("cat_elec").set({
      name: "Electronics",
      nameHi: "इलेक्ट्रॉनिक्स",
      iconName: "devices",
      sortOrder: 1,
      active: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified admin can manage categories, products, coupons, and shop settings", async () => {
  const admin = adminDb();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    admin.collection("categories").doc("cat_elec").set({
      name: "Electronics",
      nameHi: "इलेक्ट्रॉनिक्स",
      iconName: "devices",
      sortOrder: 1,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("products").doc("prod_1").set({
      name: "ZepBuds Pro ANC",
      nameHi: "ज़ेपबड्स प्रो एएनसी",
      description: "Active noise cancelling wireless earbuds with 40h battery.",
      descriptionHi: "40 घंटे बैटरी के साथ वायरलेस ईयरबड्स।",
      categoryId: "cat_elec",
      categoryName: "Electronics",
      mrp: 3999,
      price: 2499,
      stock: 25,
      imageUrl: "",
      featured: true,
      active: true,
      ratingAvg: 4.6,
      ratingCount: 12,
      offerTag: "38% OFF",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("coupons").doc("ZEP10").set({
      code: "ZEP10",
      discountType: "PERCENT",
      discountValue: 10,
      maxDiscountInr: 500,
      minOrderInr: 999,
      description: "10% off up to ₹500",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("shop_settings").doc("store").set({
      shopName: "ZEPKART",
      contactNumber: "+91 98765 43210",
      whatsappNumber: "919876543210",
      shopAddress: "42 MG Road, Bengaluru",
      deliveryChargeInr: 49,
      freeDeliveryThresholdInr: 499,
      returnPolicy: "7 days easy return.",
      termsAndConditions: "Standard store terms.",
      privacyPolicy: "We protect your privacy.",
      updatedAt: now,
    })
  );

  // Customer cannot create or modify products
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertFails(
    alice.collection("products").doc("prod_1").update({ price: 1, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    alice.collection("coupons").doc("FREE100").set({
      code: "FREE100",
      discountType: "PERCENT",
      discountValue: 100,
      maxDiscountInr: 99999,
      minOrderInr: 0,
      active: true,
      createdAt: now,
    })
  );
});

test("Customer PII isolation: profiles, addresses, cart, and wishlist are strictly owner-scoped", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = adminDb();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice Sharma",
      email: "alice@example.com",
      phone: "9876543210",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field / @DocumentId 'id' injection
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: now })
  );

  // Bob cannot read Alice's profile or list users
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());

  // Admin can view customer details
  await assertSucceeds(admin.collection("users").get());
  await assertSucceeds(admin.collection("users").doc(ALICE_UID).get());

  // Address CRUD
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
      fullName: "Alice Sharma",
      phone: "9876543210",
      line1: "14 Indiranagar",
      city: "Bengaluru",
      state: "Karnataka",
      pincode: "560038",
      label: "Home",
      defaultAddress: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("addresses").get());

  // Cart & Wishlist
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("cart").doc("prod_1").set({
      productId: "prod_1",
      quantity: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("cart").get());
});

test("Orders lifecycle: customer creates/cancels/returns own order; admin manages status; cross-user blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = adminDb();
  const now = new Date(Date.now() - 2000);

  const orderPayload = {
    userId: ALICE_UID,
    customerName: "Alice Sharma",
    customerEmail: "alice@example.com",
    customerPhone: "9876543210",
    shippingAddress: "14 Indiranagar, Bengaluru 560038",
    items: [{ productId: "prod_1", name: "ZepBuds Pro", price: 2499, quantity: 1 }],
    subtotalInr: 2499,
    deliveryChargeInr: 0,
    discountInr: 0,
    totalInr: 2499,
    paymentMethod: "COD",
    paymentStatus: "PENDING",
    status: "PENDING",
    returnStatus: "NONE",
    estimatedDelivery: "Delivery in 2-4 days",
    trackingNote: "Order placed",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(alice.collection("orders").doc("ord_1").set(orderPayload));

  // Unfiltered query by non-admin fails; filtered query by Alice succeeds
  await assertFails(alice.collection("orders").get());
  await assertSucceeds(alice.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("orders").doc("ord_1").get());

  // Customer cannot self-approve or mark DELIVERED
  await assertFails(
    alice.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin lists all orders and advances status to DELIVERED
  await assertSucceeds(admin.collection("orders").get());
  await assertSucceeds(
    admin.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      paymentStatus: "PAID",
      trackingNote: "Delivered at doorstep",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer cannot cancel once DELIVERED
  await assertFails(
    alice.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      cancelReason: "Too late",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Customer can request Return & Refund once DELIVERED
  await assertSucceeds(
    alice.collection("orders").doc("ord_1").update({
      returnStatus: "REQUESTED",
      returnReason: "Size mismatch",
      paymentStatus: "REFUND_REQUESTED",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
