const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";
const ADMIN_UID = "admin_user_0";
const ADMIN_EMAIL = "jeetkhan475@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTime = () => new Date(Date.now() - 2000);
const futureTime = () => new Date(Date.now() + 120000);

function validUserPayload(uid, overrides = {}) {
  const ts = pastTime();
  return {
    uid,
    fullName: "Virat Sharma",
    email: `${uid}@example.com`,
    phone: "9876543210",
    whatsapp: "9876543210",
    district: "Pune",
    townVillage: "Wakad",
    role: "customer",
    suspended: false,
    referralCode: "CSQ-AB12CD",
    onboardingCompleted: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPlayerPayload(uid, overrides = {}) {
  const ts = pastTime();
  return {
    userId: uid,
    fullName: "Virat Sharma",
    age: 24,
    district: "Pune",
    townVillage: "Wakad",
    allowPhoneCall: true,
    allowWhatsApp: false,
    publicPhone: "9876543210",
    publicWhatsApp: "",
    playingRole: "All-Rounder",
    designation: "Captain",
    battingStyle: "Right-hand Bat",
    bowlingStyle: "Right-arm Medium",
    yearsExperience: 6,
    achievements: "District Cup MVP 2025",
    preferredFormats: ["T20", "Leather Ball"],
    bookingCharge: 1500,
    showBookingCharge: true,
    availabilityStatus: "Available",
    approvalStatus: "pending",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validWalletPayload(uid, overrides = {}) {
  const ts = pastTime();
  return {
    userId: uid,
    balance: 0,
    totalEarned: 0,
    totalWithdrawn: 0,
    pendingWithdrawal: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validProductPayload(overrides = {}) {
  const ts = pastTime();
  return {
    name: "Pro English Willow Bat",
    category: "Cricket Bats",
    description: "Grade 1 willow balanced for T20 hitting.",
    specifications: "Weight: 1180g, Short Handle",
    regularPrice: 6500,
    discountedPrice: 5499,
    stock: 10,
    photosBase64: [],
    active: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("players").where("approvalStatus", "==", "approved").get());
  await assertFails(unauthDb.collection("products").where("active", "==", true).get());
  await assertFails(unauthDb.collection("bookings").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("wallets").doc(ALICE_UID).get());
});

test("Users: owner create/update, cross-user PII denial, role escalation & shadow fields blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid customer profile creation
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Reject self-assigning admin role
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { role: "admin" }))
  );

  // Reject ghost/shadow field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), isVerified: true })
  );

  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { createdAt: futureTime() }))
  );

  // Cross-user PII read & list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Valid profile update by owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      district: "Mumbai",
      updatedAt: pastTime(),
    })
  );

  // Owner cannot suspend/unsuspend or escalate own role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastTime(),
    })
  );
});

test("Email spoofing with email_verified=false cannot act as Admin", async () => {
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofAdminDb.collection("products").doc("prod_1").set(validProductPayload()));

  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(realAdminDb.collection("products").doc("prod_1").set(validProductPayload()));
});

test("Players: consent privacy invariant, pending default, no self-approval, approved query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Reject exposing publicWhatsApp when allowWhatsApp is false
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).set(
      validPlayerPayload(ALICE_UID, { allowWhatsApp: false, publicWhatsApp: "9876543210" })
    )
  );

  // Reject creating pre-approved player
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).set(
      validPlayerPayload(ALICE_UID, { approvalStatus: "approved" })
    )
  );

  // Valid pending player registration with photoUrl, galleryPhotos, matchVideos, and availabilityNotes
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set(
      validPlayerPayload(ALICE_UID, {
        photoUrl: "https://example.com/avatar.jpg",
        galleryPhotos: ["https://example.com/shot1.jpg", "https://example.com/shot2.jpg"],
        matchVideos: [
          { url: "https://example.com/yorker.mp4", title: "Yorker Wicket Clip", duration: "0:32" },
          { url: "https://youtu.be/dQw4w9WgXcQ", title: "Final Match 50* Runs", duration: "1:15" },
        ],
        availabilityNotes: "Available weekends & floodlight tournaments",
      })
    )
  );

  // Owner can update media gallery and videos
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      galleryPhotos: ["https://example.com/shot1.jpg"],
      matchVideos: [{ url: "https://example.com/yorker.mp4", title: "Yorker Wicket Clip", duration: "0:32" }],
      availabilityNotes: "Available evenings",
      updatedAt: pastTime(),
    })
  );

  // Reject oversized gallery (>15 items)
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      galleryPhotos: Array.from({ length: 16 }, (_, i) => `https://example.com/p${i}.jpg`),
      updatedAt: pastTime(),
    })
  );

  // Owner cannot self-approve
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      approvalStatus: "approved",
      updatedAt: pastTime(),
    })
  );

  // Another user cannot read pending player directly or list unfiltered
  await assertFails(bobDb.collection("players").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("players").get());

  // Admin approves player
  await assertSucceeds(
    adminDb.collection("players").doc(ALICE_UID).update({
      approvalStatus: "approved",
      rejectionReason: "",
      updatedAt: pastTime(),
    })
  );

  // Approved player query matches Kotlin Find Players screen
  await assertSucceeds(bobDb.collection("players").where("approvalStatus", "==", "approved").get());
  await assertSucceeds(bobDb.collection("players").doc(ALICE_UID).get());
});

test("Bookings: participant isolation, lifecycle transitions, terminal state lock", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("players").doc(ALICE_UID).set(
      validPlayerPayload(ALICE_UID, { approvalStatus: "approved" })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext("charlie_3").firestore();
  const ts = pastTime();

  const bookingPayload = {
    requesterId: BOB_UID,
    requesterName: "Bob Captain",
    requesterPhone: "9123456789",
    playerId: ALICE_UID,
    playerName: "Virat Sharma",
    playerRole: "All-Rounder",
    participantUids: [BOB_UID, ALICE_UID],
    matchDate: "2026-12-20",
    matchTime: "07:30 AM",
    venueLocation: "MCA Stadium Ground B",
    matchFormat: "T20",
    offeredFee: 1500,
    matchNotes: "Bring white kit",
    status: "Pending",
    createdAt: ts,
    updatedAt: ts,
  };

  // Self-booking rejected
  await assertFails(
    aliceDb.collection("bookings").doc("b_self").set({
      ...bookingPayload,
      requesterId: ALICE_UID,
      participantUids: [ALICE_UID, ALICE_UID],
    })
  );

  // Valid booking by Bob for Alice
  await assertSucceeds(bobDb.collection("bookings").doc("b_1").set(bookingPayload));

  // Outsider denied read/list
  await assertFails(outsiderDb.collection("bookings").doc("b_1").get());
  await assertFails(bobDb.collection("bookings").get()); // unfiltered list denied

  // Participant-filtered query succeeds (mirrors Kotlin repository)
  await assertSucceeds(
    bobDb.collection("bookings").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Requester cannot accept their own booking
  await assertFails(
    bobDb.collection("bookings").doc("b_1").update({ status: "Accepted", updatedAt: pastTime() })
  );

  // Player accepts -> completes
  await assertSucceeds(
    aliceDb.collection("bookings").doc("b_1").update({ status: "Accepted", updatedAt: pastTime() })
  );
  await assertSucceeds(
    aliceDb.collection("bookings").doc("b_1").update({ status: "Completed", updatedAt: pastTime() })
  );

  // Terminal state lock: cannot reopen Completed booking
  await assertFails(
    aliceDb.collection("bookings").doc("b_1").update({ status: "Accepted", updatedAt: pastTime() })
  );
});

test("Wallets, Referrals & Withdrawals: prevent forgery, allow conservation-of-funds withdrawal, admin payout", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Owner cannot forge initial balance
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).set(validWalletPayload(ALICE_UID, { balance: 500 }))
  );
  await assertSucceeds(aliceDb.collection("wallets").doc(ALICE_UID).set(validWalletPayload(ALICE_UID)));

  // Owner cannot self-credit balance
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      balance: 100,
      totalEarned: 100,
      updatedAt: pastTime(),
    })
  );

  // Admin credits ₹200 referral reward
  await assertSucceeds(
    adminDb.collection("wallets").doc(ALICE_UID).update({
      balance: 200,
      totalEarned: 200,
      updatedAt: pastTime(),
    })
  );

  // Owner submits ₹100 withdrawal (exact conservation: balance 200->100, pending 0->100)
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      balance: 100,
      pendingWithdrawal: 100,
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("w_1").set({
      userId: ALICE_UID,
      userName: "Virat Sharma",
      amount: 100,
      method: "UPI",
      upiId: "virat@upi",
      status: "Pending",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Non-admin cannot approve own withdrawal
  await assertFails(
    aliceDb.collection("withdrawals").doc("w_1").update({
      status: "Approved",
      payoutReferenceId: "FAKEUTR",
      updatedAt: pastTime(),
    })
  );

  // Admin approves withdrawal
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("w_1").update({
      status: "Approved",
      payoutReferenceId: "UTR123456789",
      adminNote: "Paid via UPI",
      updatedAt: pastTime(),
    })
  );

  // Wallet transaction ledger is immutable
  await assertSucceeds(
    aliceDb.collection("wallet_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "Withdrawal",
      amount: 100,
      direction: "debit",
      description: "Withdrawal request via UPI",
      referenceId: "w_1",
      createdAt: pastTime(),
    })
  );
  await assertFails(aliceDb.collection("wallet_transactions").doc("tx_1").update({ amount: 1 }));
  await assertFails(aliceDb.collection("wallet_transactions").doc("tx_1").delete());
});

test("Store Products & Orders: active query, stock update, owner cancel only while Placed/Confirmed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(adminDb.collection("products").doc("bat_1").set(validProductPayload()));
  await assertSucceeds(aliceDb.collection("products").where("active", "==", true).get());

  // Non-admin cannot change product price
  await assertFails(
    aliceDb.collection("products").doc("bat_1").update({ discountedPrice: 1, updatedAt: pastTime() })
  );

  // Stock deduction during order placement succeeds
  await assertSucceeds(
    aliceDb.collection("products").doc("bat_1").update({ stock: 9, updatedAt: pastTime() })
  );

  const ts = pastTime();
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      customerName: "Virat Sharma",
      customerPhone: "9876543210",
      district: "Pune",
      townVillage: "Wakad",
      pinCode: "411057",
      addressLine: "12 Stadium Road",
      paymentMethod: "Cash on Delivery",
      items: [{ productId: "bat_1", productName: "Pro English Willow Bat", quantity: 1, discountedPrice: 5499 }],
      subtotal: 6500,
      totalSavings: 1001,
      totalAmount: 5499,
      status: "Order Placed",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can cancel while Order Placed
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "Cancelled",
      updatedAt: pastTime(),
    })
  );

  // Admin ships another order -> owner cannot cancel Shipped order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_2").set({
      userId: ALICE_UID,
      customerName: "Virat Sharma",
      customerPhone: "9876543210",
      district: "Pune",
      townVillage: "Wakad",
      pinCode: "411057",
      addressLine: "12 Stadium Road",
      paymentMethod: "UPI Payment",
      upiTransactionId: "UPI99887766",
      items: [{ productId: "bat_1", productName: "Pro English Willow Bat", quantity: 1, discountedPrice: 5499 }],
      subtotal: 6500,
      totalSavings: 1001,
      totalAmount: 5499,
      status: "Order Placed",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_2").update({
      status: "Shipped",
      trackingNote: "BlueDart AWB123",
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_2").update({
      status: "Cancelled",
      updatedAt: pastTime(),
    })
  );
});

test("Referrals, Phone Registry, Atomic Player Role Upgrade, Announcements & Reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastTime();

  // Alice sets up profile, phone registry, and referral code
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("phone_registry").doc("p_9876543210").set({
      ownerId: ALICE_UID,
      kind: "phone",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("CSQ-AB12CD").set({
      referrerUid: ALICE_UID,
      code: "CSQ-AB12CD",
      createdAt: ts,
    })
  );

  // Bob cannot read Alice's phone_registry entry
  await assertFails(bobDb.collection("phone_registry").doc("p_9876543210").get());

  // Bob signs up with Alice's referral code
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(
      validUserPayload(BOB_UID, {
        phone: "9988776655",
        whatsapp: "9988776655",
        referralCode: "CSQ-XY98ZW",
        referredByCode: "CSQ-AB12CD",
        referredByUid: ALICE_UID,
      })
    )
  );
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set({
      referrerUid: ALICE_UID,
      referredUserId: BOB_UID,
      referredUserName: "Bob Player",
      referralCode: "CSQ-AB12CD",
      status: "Registered",
      rewardAmount: 100,
      rewardCredited: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob atomically registers as a player, upgrades role to 'player', and marks referral Pending Verification
  const batch = bobDb.batch();
  batch.set(bobDb.collection("players").doc(BOB_UID), validPlayerPayload(BOB_UID));
  batch.update(bobDb.collection("users").doc(BOB_UID), { role: "player", updatedAt: pastTime() });
  batch.update(bobDb.collection("referrals").doc(BOB_UID), {
    status: "Pending Verification",
    updatedAt: pastTime(),
  });
  await assertSucceeds(batch.commit());

  // Admin publishes announcement, Bob reads active announcements, Bob cannot publish
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      title: "District T20 Cup Open",
      body: "Register your squad before Friday.",
      priority: "Tournament",
      active: true,
      authorUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("announcements").where("active", "==", true).get());
  await assertFails(
    bobDb.collection("announcements").doc("ann_fake").set({
      title: "Fake",
      body: "Not allowed",
      priority: "Normal",
      active: true,
      authorUid: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob submits support report and reads own reports; Alice cannot read Bob's report
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      reporterName: "Bob Player",
      targetType: "Support",
      subject: "Need help with match timing",
      details: "How do I update my availability status?",
      status: "Open",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("reports").where("reporterId", "==", BOB_UID).get());
  await assertFails(aliceDb.collection("reports").doc("rep_1").get());
});

test("Multi-account Google Sign-In: two separate UIDs can onboard with the same phone & WhatsApp number", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const sharedPhone = "9876543210";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(ALICE_UID, {
        fullName: "Alice Account",
        phone: sharedPhone,
        whatsapp: sharedPhone,
        referralCode: "CSQ-ALICE1",
      })
    )
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(
      validUserPayload(BOB_UID, {
        fullName: "Bob Second Account",
        phone: sharedPhone,
        whatsapp: sharedPhone,
        referralCode: "CSQ-BOB002",
      })
    )
  );

  const aliceSnap = await aliceDb.collection("users").doc(ALICE_UID).get();
  const bobSnap = await bobDb.collection("users").doc(BOB_UID).get();
  if (aliceSnap.data().fullName !== "Alice Account" || bobSnap.data().fullName !== "Bob Second Account") {
    throw new Error("Separate UIDs sharing a phone number must remain completely isolated.");
  }
});

test("Social UserSummaries & Follow System: self-follow denied, follow/unfollow atomic counters synced, no self-verify", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime();

  const summaryPayload = (uid, name, username) => ({
    userId: uid,
    fullName: name,
    username,
    role: "customer",
    verifiedPlayer: false,
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    createdAt: ts,
    updatedAt: ts,
  });

  // Cannot self-verify on create
  await assertFails(
    aliceDb.collection("user_summaries").doc(ALICE_UID).set({
      ...summaryPayload(ALICE_UID, "Alice", "@alice"),
      verifiedPlayer: true,
    })
  );

  await assertSucceeds(aliceDb.collection("user_summaries").doc(ALICE_UID).set(summaryPayload(ALICE_UID, "Alice", "@alice")));
  await assertSucceeds(bobDb.collection("user_summaries").doc(BOB_UID).set(summaryPayload(BOB_UID, "Bob", "@bob")));

  // Self-follow rejected
  await assertFails(
    aliceDb.collection("follows").doc(`${ALICE_UID}_${ALICE_UID}`).set({
      followerId: ALICE_UID,
      followingId: ALICE_UID,
      followerName: "Alice",
      followingName: "Alice",
      createdAt: ts,
    })
  );

  // Alice follows Bob (atomic batch matching SocialRepository.toggleFollow)
  const followBatch = aliceDb.batch();
  followBatch.set(aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`), {
    followerId: ALICE_UID,
    followingId: BOB_UID,
    followerName: "Alice",
    followerUsername: "@alice",
    followingName: "Bob",
    followingUsername: "@bob",
    createdAt: ts,
  });
  followBatch.update(aliceDb.collection("user_summaries").doc(ALICE_UID), {
    followingCount: 1,
    updatedAt: pastTime(),
  });
  followBatch.update(aliceDb.collection("user_summaries").doc(BOB_UID), {
    followersCount: 1,
    updatedAt: pastTime(),
  });
  await assertSucceeds(followBatch.commit());

  // Duplicate follow update denied
  await assertFails(
    aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).update({ followerName: "Dup" })
  );

  // Alice unfollows Bob atomically
  const unfollowBatch = aliceDb.batch();
  unfollowBatch.delete(aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`));
  unfollowBatch.update(aliceDb.collection("user_summaries").doc(ALICE_UID), {
    followingCount: 0,
    updatedAt: pastTime(),
  });
  unfollowBatch.update(aliceDb.collection("user_summaries").doc(BOB_UID), {
    followersCount: 0,
    updatedAt: pastTime(),
  });
  await assertSucceeds(unfollowBatch.commit());
});

test("Social Posts, Likes, Comments, Reports & Admin Moderation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastTime();

  // Empty post rejected
  await assertFails(
    aliceDb.collection("posts").doc("p_empty").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      postType: "text",
      caption: "",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid text post created
  await assertSucceeds(
    aliceDb.collection("posts").doc("p_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "@alice",
      authorRole: "Batsman",
      authorVerified: true,
      postType: "text",
      caption: "Great morning nets session!",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-author cannot edit caption
  await assertFails(
    bobDb.collection("posts").doc("p_1").update({ caption: "Hacked", updatedAt: pastTime() })
  );

  // Bob likes Alice's post atomically
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("posts").doc("p_1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    userName: "Bob",
    createdAt: ts,
  });
  likeBatch.update(bobDb.collection("posts").doc("p_1"), {
    likesCount: 1,
    updatedAt: pastTime(),
  });
  await assertSucceeds(likeBatch.commit());

  // Bob comments on Alice's post atomically
  const commentBatch = bobDb.batch();
  commentBatch.set(bobDb.collection("posts").doc("p_1").collection("comments").doc("c_1"), {
    postId: "p_1",
    authorId: BOB_UID,
    authorName: "Bob",
    text: "Keep smashing it!",
    createdAt: ts,
  });
  commentBatch.update(bobDb.collection("posts").doc("p_1"), {
    commentsCount: 1,
    updatedAt: pastTime(),
  });
  await assertSucceeds(commentBatch.commit());

  // Bob reports Alice's post
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_post_1").set({
      reporterId: BOB_UID,
      reporterName: "Bob",
      targetType: "Post",
      targetId: "p_1",
      subject: "Spam check",
      details: "Testing post moderation report",
      status: "Open",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin moderates & deletes post
  await assertSucceeds(adminDb.collection("posts").doc("p_1").delete());
});

test("Stories (24h Expiry): creation constraints, view logging & owner-only viewer list privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime();
  const validExpiry = new Date(Date.now() + 24 * 60 * 60 * 1000);
  const expiredTs = new Date(Date.now() - 60 * 1000);
  const tooLongExpiry = new Date(Date.now() + 30 * 60 * 60 * 1000);

  // Reject already-expired or >25h stories
  await assertFails(
    aliceDb.collection("stories").doc("s_past").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      storyType: "text",
      textContent: "Expired story",
      viewsCount: 0,
      expiresAt: expiredTs,
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("stories").doc("s_long").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      storyType: "text",
      textContent: "Too long",
      viewsCount: 0,
      expiresAt: tooLongExpiry,
      createdAt: ts,
    })
  );

  // Valid 24h story
  await assertSucceeds(
    aliceDb.collection("stories").doc("s_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "@alice",
      storyType: "text",
      textContent: "Ready for Sunday T20!",
      backgroundTone: "emerald",
      viewsCount: 0,
      expiresAt: validExpiry,
      createdAt: ts,
    })
  );

  // Bob records view atomically
  const viewBatch = bobDb.batch();
  viewBatch.set(bobDb.collection("stories").doc("s_1").collection("views").doc(BOB_UID), {
    viewerId: BOB_UID,
    viewerName: "Bob",
    viewedAt: ts,
  });
  viewBatch.update(bobDb.collection("stories").doc("s_1"), {
    viewsCount: 1,
  });
  await assertSucceeds(viewBatch.commit());

  // Non-owner cannot list all story viewers
  await assertFails(bobDb.collection("stories").doc("s_1").collection("views").get());

  // Owner can list viewers and delete own story
  await assertSucceeds(aliceDb.collection("stories").doc("s_1").collection("views").get());
  await assertSucceeds(aliceDb.collection("stories").doc("s_1").delete());
});


