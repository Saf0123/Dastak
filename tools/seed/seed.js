'use strict';

const fs = require('fs');
const path = require('path');
const readline = require('readline');
const admin = require('firebase-admin');

const SEED_STUDENTS = [
  {
    email: 'student01@example.com',
    fullName: 'Test Ayesha Khan',
    hometown: 'Lahore',
    degreeProgram: 'BSc Computer Science',
    yearOfStudy: 2,
    interests: ['Coding', 'Cricket', 'Coffee'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student02@example.com',
    fullName: 'Test Bilal Ahmed',
    hometown: 'Karachi',
    degreeProgram: 'MSc Data Science',
    yearOfStudy: 7,
    interests: ['Coding', 'Football', 'Photography'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student03@example.com',
    fullName: 'Test Fatima Tariq',
    hometown: 'Islamabad',
    degreeProgram: 'BBA Finance',
    yearOfStudy: 3,
    interests: ['Reading', 'Coffee', 'Debate'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student04@example.com',
    fullName: 'Test Hamza Malik',
    hometown: 'Lahore',
    degreeProgram: 'BEng Mechanical Engineering',
    yearOfStudy: 4,
    interests: ['Cricket', 'Hiking', 'Gaming'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student05@example.com',
    fullName: 'Test Sana Qureshi',
    hometown: 'Rawalpindi',
    degreeProgram: 'LLM International Law',
    yearOfStudy: 7,
    interests: ['Debate', 'Reading', 'Halal food'],
    studyStatus: 'ALUMNI',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student06@example.com',
    fullName: 'Test Zainab Raza',
    hometown: 'Karachi',
    degreeProgram: 'BSc Economics',
    yearOfStudy: 1,
    interests: ['Photography', 'Halal food', 'Coffee'],
    studyStatus: 'PRE_DEPARTURE',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student07@example.com',
    fullName: 'Test Usman Farooq',
    hometown: 'Peshawar',
    degreeProgram: 'MSc Cybersecurity',
    yearOfStudy: 7,
    interests: ['Coding', 'Hiking', 'Cricket'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student08@example.com',
    fullName: 'Test Hira Nawaz',
    hometown: 'Multan',
    degreeProgram: 'MBBS Medicine',
    yearOfStudy: 5,
    interests: ['Reading', 'Halal food', 'Photography'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'VERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student09@example.com',
    fullName: 'Test Saad Mahmood',
    hometown: 'Faisalabad',
    degreeProgram: 'BEng Civil Engineering',
    yearOfStudy: 2,
    interests: ['Football', 'Gaming', 'Cricket'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'PENDING',
    rejectionReason: '',
  },
  {
    email: 'student10@example.com',
    fullName: 'Test Mahnoor Shah',
    hometown: 'Islamabad',
    degreeProgram: 'BA International Relations',
    yearOfStudy: 3,
    interests: ['Debate', 'Coffee', 'Hiking'],
    studyStatus: 'PRE_DEPARTURE',
    verificationStatus: 'PENDING',
    rejectionReason: '',
  },
  {
    email: 'student11@example.com',
    fullName: 'Test Daniyal Sheikh',
    hometown: 'Quetta',
    degreeProgram: 'BSc Mathematics',
    yearOfStudy: 1,
    interests: ['Coding', 'Gaming', 'Reading'],
    studyStatus: 'PRE_DEPARTURE',
    verificationStatus: 'UNVERIFIED',
    rejectionReason: '',
  },
  {
    email: 'student12@example.com',
    fullName: 'Test Iqra Javed',
    hometown: 'Sialkot',
    degreeProgram: 'MSc Artificial Intelligence',
    yearOfStudy: 7,
    interests: ['Coding', 'Photography', 'Halal food'],
    studyStatus: 'CURRENTLY_ABROAD',
    verificationStatus: 'REJECTED',
    rejectionReason: 'Student ID image was unclear. Please upload a clearer photo.',
  },
];

function askConfirmation(question) {
  const rl = readline.createInterface({
    input: process.stdin,
    output: process.stdout,
  });
  return new Promise((resolve) => {
    rl.question(question, (answer) => {
      rl.close();
      const normalized = (answer || '').trim().toLowerCase();
      resolve(normalized === 'y' || normalized === 'yes');
    });
  });
}

function loadServiceAccount() {
  const rawKeyPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
  if (!rawKeyPath || !rawKeyPath.trim()) {
    throw new Error('GOOGLE_APPLICATION_CREDENTIALS environment variable is not set.');
  }
  const cleanedPath = rawKeyPath.trim().replace(/^["']+|["']+$/g, '');
  const resolved = path.resolve(cleanedPath);
  if (!fs.existsSync(resolved)) {
    throw new Error('Service account key file specified by GOOGLE_APPLICATION_CREDENTIALS was not found.');
  }
  let parsed;
  try {
    parsed = JSON.parse(fs.readFileSync(resolved, 'utf8'));
  } catch (e) {
    throw new Error('Could not parse service account JSON from GOOGLE_APPLICATION_CREDENTIALS.');
  }
  if (!parsed || typeof parsed.project_id !== 'string' || !parsed.project_id.trim()) {
    throw new Error('Service account key does not contain a valid project_id.');
  }
  return parsed;
}

function getSeedPassword() {
  const pw = process.env.SEED_PASSWORD;
  if (!pw || !pw.trim()) {
    throw new Error('SEED_PASSWORD environment variable is not set.');
  }
  if (pw.length < 6) {
    throw new Error('SEED_PASSWORD must be at least 6 characters for Firebase Authentication.');
  }
  return pw;
}

async function getUserByEmailOrNull(auth, email) {
  try {
    return await auth.getUserByEmail(email);
  } catch (err) {
    if (err && err.code === 'auth/user-not-found') {
      return null;
    }
    throw err;
  }
}

async function upsertAuthStudent(auth, email, fullName, password) {
  const existing = await getUserByEmailOrNull(auth, email);
  if (existing) {
    await auth.updateUser(existing.uid, {
      displayName: fullName,
      emailVerified: true,
      password,
    });
    return { uid: existing.uid, created: false };
  }
  const created = await auth.createUser({
    email,
    password,
    displayName: fullName,
    emailVerified: true,
  });
  return { uid: created.uid, created: true };
}

/**
 * Mirrors CommunityController.autoJoinDefaultGroups:
 * matches groups where (type == "city" && matchKey == city)
 * or (type == "university" && matchKey == universityName),
 * adding uid to memberIds and incrementing memberCount only if not already present.
 */
async function addStudentToDefaultGroups(db, uid, city, universityName) {
  const [citySnap, uniSnap] = await Promise.all([
    db.collection('groups').where('type', '==', 'city').where('matchKey', '==', city).get(),
    db.collection('groups').where('type', '==', 'university').where('matchKey', '==', universityName).get(),
  ]);

  const groupRefs = new Map();
  for (const doc of citySnap.docs) groupRefs.set(doc.id, doc.ref);
  for (const doc of uniSnap.docs) groupRefs.set(doc.id, doc.ref);

  let joinedCount = 0;
  for (const ref of groupRefs.values()) {
    const added = await db.runTransaction(async (tx) => {
      const snap = await tx.get(ref);
      if (!snap.exists) return false;
      const data = snap.data() || {};
      const memberIds = Array.isArray(data.memberIds) ? data.memberIds : [];
      if (memberIds.includes(uid)) {
        return false;
      }
      const nextCount = memberIds.length + 1;
      tx.update(ref, {
        memberIds: admin.firestore.FieldValue.arrayUnion(uid),
        memberCount: typeof data.memberCount === 'number' ? data.memberCount + 1 : nextCount,
      });
      return true;
    });
    if (added) joinedCount++;
  }
  return joinedCount;
}

async function runSeed(auth, db, projectId) {
  const password = getSeedPassword();

  const uniSnap = await db.collection('universities').get();
  if (uniSnap.empty) {
    console.error(`No universities found in Firestore collection "universities" (project: ${projectId}). Stopping.`);
    process.exitCode = 1;
    return;
  }

  const universities = uniSnap.docs.map((d) => {
    const data = d.data() || {};
    return {
      universityId: d.id,
      universityName: typeof data.name === 'string' ? data.name : '',
      city: typeof data.city === 'string' ? data.city : '',
      country: typeof data.country === 'string' ? data.country : '',
    };
  });

  console.log(`Firebase Project ID : ${projectId}`);
  console.log(`Action              : SEED 12 demo students (8 VERIFIED, 2 PENDING, 1 UNVERIFIED, 1 REJECTED; all ACTIVE)`);
  console.log(`Universities found  : ${universities.length} (${universities.map((u) => u.universityName || u.universityId).join(', ')})`);

  const ok = await askConfirmation(`Confirm seeding into project "${projectId}"? (y/N): `);
  if (!ok) {
    console.log('Cancelled. Nothing was written.');
    return;
  }

  let authCreated = 0;
  let authUpdated = 0;
  let groupsJoinedTotal = 0;

  for (let i = 0; i < SEED_STUDENTS.length; i++) {
    const spec = SEED_STUDENTS[i];
    const uni = universities[i % universities.length];
    const { uid, created } = await upsertAuthStudent(auth, spec.email, spec.fullName, password);
    if (created) authCreated++;
    else authUpdated++;

    const userRef = db.collection('users').doc(uid);
    const existingProfile = await userRef.get();
    const existingData = existingProfile.exists ? existingProfile.data() : null;
    const createdAtValue = existingData && existingData.createdAt
      ? existingData.createdAt
      : admin.firestore.FieldValue.serverTimestamp();

    const profileData = {
      fullName: spec.fullName,
      role: 'STUDENT',
      accountStatus: 'ACTIVE',
      createdAt: createdAtValue,
      universityId: uni.universityId,
      universityName: uni.universityName,
      city: uni.city,
      country: uni.country,
      hometown: spec.hometown,
      degreeProgram: spec.degreeProgram,
      yearOfStudy: spec.yearOfStudy,
      interests: spec.interests,
      studyStatus: spec.studyStatus,
      verificationStatus: spec.verificationStatus,
      rejectionReason: spec.rejectionReason,
    };

    await userRef.set(profileData);

    let joined = 0;
    if (spec.verificationStatus === 'VERIFIED') {
      joined = await addStudentToDefaultGroups(db, uid, uni.city, uni.universityName);
      groupsJoinedTotal += joined;
    }

    console.log(
      `[SEEDED] ${spec.email} (${spec.verificationStatus}) -> ${uni.universityName} (${uni.city}), joined ${joined} new default group(s)`
    );
  }

  console.log(`Done. Auth created: ${authCreated}, Auth reused/updated: ${authUpdated}, new group memberships added: ${groupsJoinedTotal}.`);
}

async function runRemove(auth, db, projectId) {
  console.log(`Firebase Project ID : ${projectId}`);
  console.log(`Action              : REMOVE only seeded accounts (${SEED_STUDENTS[0].email} .. ${SEED_STUDENTS[SEED_STUDENTS.length - 1].email}), their users/{uid} docs, and their group memberships`);

  const ok = await askConfirmation(`Confirm removal from project "${projectId}"? (y/N): `);
  if (!ok) {
    console.log('Cancelled. Nothing was deleted.');
    return;
  }

  let removedCount = 0;
  let skippedCount = 0;
  let groupMembershipsRemoved = 0;

  for (const spec of SEED_STUDENTS) {
    const userRecord = await getUserByEmailOrNull(auth, spec.email);
    if (!userRecord) {
      skippedCount++;
      console.log(`[SKIP] ${spec.email} not found in Authentication.`);
      continue;
    }

    const uid = userRecord.uid;
    const groupsSnap = await db.collection('groups').where('memberIds', 'array-contains', uid).get();
    for (const groupDoc of groupsSnap.docs) {
      const removed = await db.runTransaction(async (tx) => {
        const snap = await tx.get(groupDoc.ref);
        if (!snap.exists) return false;
        const data = snap.data() || {};
        const memberIds = Array.isArray(data.memberIds) ? data.memberIds : [];
        if (!memberIds.includes(uid)) return false;
        const nextCount = typeof data.memberCount === 'number'
          ? Math.max(0, data.memberCount - 1)
          : Math.max(0, memberIds.length - 1);
        tx.update(groupDoc.ref, {
          memberIds: admin.firestore.FieldValue.arrayRemove(uid),
          memberCount: nextCount,
        });
        return true;
      });
      if (removed) groupMembershipsRemoved++;
    }

    await db.collection('users').doc(uid).delete();
    await auth.deleteUser(uid);
    removedCount++;
    console.log(`[REMOVED] ${spec.email} (uid=${uid})`);
  }

  console.log(`Done. Removed accounts: ${removedCount}, not present: ${skippedCount}, group memberships removed: ${groupMembershipsRemoved}.`);
}

async function main() {
  const args = process.argv.slice(2);
  const removeMode = args.includes('--remove');
  const unknownArgs = args.filter((a) => a !== '--remove');
  if (unknownArgs.length > 0) {
    console.error(`Unknown option(s): ${unknownArgs.join(', ')}. Supported: node seed.js [--remove]`);
    process.exitCode = 1;
    return;
  }

  const serviceAccount = loadServiceAccount();
  const projectId = serviceAccount.project_id;

  admin.initializeApp({
    credential: admin.credential.cert(serviceAccount),
    projectId,
  });

  const auth = admin.auth();
  const db = admin.firestore();

  if (removeMode) {
    await runRemove(auth, db, projectId);
  } else {
    await runSeed(auth, db, projectId);
  }
}

main().catch((err) => {
  console.error('Seed script failed:', err && err.message ? err.message : err);
  process.exit(1);
});
