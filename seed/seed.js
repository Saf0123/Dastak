'use strict';

const fs = require('fs');
const path = require('path');
const readline = require('readline');
const admin = require('firebase-admin');

const DEFAULT_PROJECT_ID = 'dastak-2cc24';
const KEY_PATH = path.join(__dirname, 'serviceAccountKey.json');

const MS_PER_MINUTE = 60 * 1000;
const MS_PER_HOUR = 60 * MS_PER_MINUTE;
const MS_PER_DAY = 24 * MS_PER_HOUR;

function printKeyInstructions() {
  console.error('');
  console.error('Missing service account key file:');
  console.error(`  ${KEY_PATH}`);
  console.error('');
  console.error('To download it:');
  console.error('  1. Open Firebase Console -> select project "' + DEFAULT_PROJECT_ID + '".');
  console.error('  2. Go to Project settings (gear icon) -> Service accounts.');
  console.error('  3. Click "Generate new private key" -> "Generate key".');
  console.error('  4. Save the downloaded JSON file as: seed\\serviceAccountKey.json');
  console.error('     (It is listed in .gitignore so it will not be committed.)');
  console.error('');
}

function printUsage() {
  console.error('Usage:');
  console.error('  node seed.js --email <your-account-email> [--clean] [--yes-project <project-id>]');
}

function parseArgs(argv) {
  let email = null;
  let clean = false;
  let yesProject = null;

  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    if (arg === '--email') {
      if (i + 1 >= argv.length) {
        throw new Error('Missing value after --email');
      }
      email = argv[++i].trim();
    } else if (arg.startsWith('--email=')) {
      email = arg.slice('--email='.length).trim();
    } else if (arg === '--clean') {
      clean = true;
    } else if (arg === '--yes-project') {
      if (i + 1 >= argv.length) {
        throw new Error('Missing value after --yes-project');
      }
      yesProject = argv[++i].trim();
    } else if (arg.startsWith('--yes-project=')) {
      yesProject = arg.slice('--yes-project='.length).trim();
    } else {
      throw new Error(`Unknown option: ${arg}`);
    }
  }

  if (!email) {
    throw new Error('--email is required.');
  }
  return { email, clean, yesProject };
}

function loadServiceAccount() {
  if (!fs.existsSync(KEY_PATH)) {
    printKeyInstructions();
    process.exit(1);
  }
  let parsed;
  try {
    parsed = JSON.parse(fs.readFileSync(KEY_PATH, 'utf8'));
  } catch (err) {
    console.error(`Failed to parse ${KEY_PATH} as JSON: ${err.message}`);
    process.exit(1);
  }
  if (!parsed || typeof parsed.project_id !== 'string' || !parsed.project_id.trim()) {
    console.error(`Invalid serviceAccountKey.json: missing "project_id".`);
    process.exit(1);
  }
  return parsed;
}

function promptLine(question) {
  const rl = readline.createInterface({
    input: process.stdin,
    output: process.stdout,
  });
  return new Promise((resolve) => {
    rl.question(question, (answer) => {
      rl.close();
      resolve(answer);
    });
  });
}

function hoursAgo(hours, minutes = 0) {
  const ms = Date.now() - (hours * MS_PER_HOUR + minutes * MS_PER_MINUTE);
  return admin.firestore.Timestamp.fromDate(new Date(ms));
}

function monthsAgo(months, extraDays = 0) {
  const d = new Date();
  d.setMonth(d.getMonth() - months);
  d.setDate(d.getDate() - extraDays);
  return admin.firestore.Timestamp.fromDate(d);
}

/** Matches ChatController.directChatId(a, b): lexicographical compareTo order. */
function directChatId(a, b) {
  return a < b ? `${a}_${b}` : `${b}_${a}`;
}

function assertDemoId(id, context) {
  if (typeof id !== 'string' || !id.startsWith('demo_')) {
    throw new Error(`Safety guard failed: expected "demo_" ID for ${context}, got "${id}".`);
  }
}

function domainFromUniversityName(name) {
  const slug = String(name || 'university')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '')
    .slice(0, 24);
  return `${slug || 'university'}.edu`;
}

function pickExtraUniversities(myCity) {
  const cityLower = String(myCity || '').trim().toLowerCase();
  const first =
    cityLower === 'birmingham'
      ? {
          id: 'demo_uni_2',
          name: 'Clydebridge University',
          city: 'Glasgow',
          country: 'United Kingdom',
          emailDomain: 'clydebridge.ac.uk',
        }
      : {
          id: 'demo_uni_2',
          name: 'Astonhall University',
          city: 'Birmingham',
          country: 'United Kingdom',
          emailDomain: 'astonhall.ac.uk',
        };

  const second =
    cityLower === 'toronto'
      ? {
          id: 'demo_uni_3',
          name: 'Pacific Coast Institute',
          city: 'Vancouver',
          country: 'Canada',
          emailDomain: 'pacificcoast.ca',
        }
      : {
          id: 'demo_uni_3',
          name: 'Maple Leaf University',
          city: 'Toronto',
          country: 'Canada',
          emailDomain: 'mapleleaf.ca',
        };

  return [first, second];
}

function buildDemoStudents(myProfile, extraUnis) {
  const u2 = extraUnis[0];
  const u3 = extraUnis[1];

  return [
    {
      id: 'demo_u1',
      data: {
        fullName: 'Ayesha Siddiqui',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(220),
        universityId: myProfile.universityId,
        universityName: myProfile.universityName,
        city: myProfile.city,
        country: myProfile.country,
        hometown: 'Lahore',
        degreeProgram: 'BSc Computer Science',
        yearOfStudy: 2,
        interests: ['Study', 'Food', 'Cricket'],
        studyStatus: 'CURRENTLY_ABROAD',
        verificationStatus: 'VERIFIED',
        rejectionReason: '',
      },
    },
    {
      id: 'demo_u2',
      data: {
        fullName: 'Bilal Mahmood',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(190),
        universityId: myProfile.universityId,
        universityName: myProfile.universityName,
        city: myProfile.city,
        country: myProfile.country,
        hometown: 'Karachi',
        degreeProgram: 'MSc Data Science',
        yearOfStudy: 1,
        interests: ['Football', 'Photography', 'Study'],
        studyStatus: 'CURRENTLY_ABROAD',
        verificationStatus: 'VERIFIED',
        rejectionReason: '',
      },
    },
    {
      id: 'demo_u3',
      data: {
        fullName: 'Hira Qureshi',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(168),
        universityId: myProfile.universityId,
        universityName: myProfile.universityName,
        city: myProfile.city,
        country: myProfile.country,
        hometown: 'Islamabad',
        degreeProgram: 'BBA Finance',
        yearOfStudy: 3,
        interests: ['Food', 'Music', 'Travel'],
        studyStatus: 'CURRENTLY_ABROAD',
        verificationStatus: 'VERIFIED',
        rejectionReason: '',
      },
    },
    {
      id: 'demo_u4',
      data: {
        fullName: 'Hamza Tariq',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(144),
        universityId: myProfile.universityId,
        universityName: myProfile.universityName,
        city: myProfile.city,
        country: myProfile.country,
        hometown: 'Rawalpindi',
        degreeProgram: 'BEng Mechanical Engineering',
        yearOfStudy: 4,
        interests: ['Cricket', 'Hiking', 'Gaming'],
        studyStatus: 'ALUMNI',
        verificationStatus: 'VERIFIED',
        rejectionReason: '',
      },
    },
    {
      id: 'demo_u5',
      data: {
        fullName: 'Zainab Farooq',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(120),
        universityId: u2.id,
        universityName: u2.name,
        city: u2.city,
        country: u2.country,
        hometown: 'Peshawar',
        degreeProgram: 'LLM International Law',
        yearOfStudy: 2,
        interests: ['Travel', 'Study', 'Photography'],
        studyStatus: 'CURRENTLY_ABROAD',
        verificationStatus: 'VERIFIED',
        rejectionReason: '',
      },
    },
    {
      id: 'demo_u6',
      data: {
        fullName: 'Usman Raza',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(96),
        universityId: u3.id,
        universityName: u3.name,
        city: u3.city,
        country: u3.country,
        hometown: 'Multan',
        degreeProgram: 'BSc Economics',
        yearOfStudy: 1,
        interests: ['Hiking', 'Food', 'Music'],
        studyStatus: 'PRE_DEPARTURE',
        verificationStatus: 'VERIFIED',
        rejectionReason: '',
      },
    },
    {
      id: 'demo_u7',
      data: {
        fullName: 'Saad Nawaz',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(48),
        universityId: myProfile.universityId,
        universityName: myProfile.universityName,
        city: myProfile.city,
        country: myProfile.country,
        hometown: 'Faisalabad',
        degreeProgram: 'BEng Civil Engineering',
        yearOfStudy: 1,
        interests: ['Football', 'Gaming'],
        studyStatus: 'PRE_DEPARTURE',
        verificationStatus: 'UNVERIFIED',
        rejectionReason: '',
      },
    },
    {
      id: 'demo_u8',
      data: {
        fullName: 'Mahnoor Javed',
        role: 'STUDENT',
        accountStatus: 'ACTIVE',
        createdAt: hoursAgo(24),
        universityId: u2.id,
        universityName: u2.name,
        city: u2.city,
        country: u2.country,
        hometown: 'Quetta',
        degreeProgram: 'MSc Public Health',
        yearOfStudy: 3,
        interests: ['Food', 'Photography'],
        studyStatus: 'CURRENTLY_ABROAD',
        verificationStatus: 'PENDING',
        rejectionReason: '',
      },
    },
  ];
}

function buildGroupsAndMessages(myProfile, studentById, extraUnis) {
  const meId = myProfile.uid;
  const meName = myProfile.fullName;
  const u2 = extraUnis[0];

  const groupsSpec = [
    {
      id: 'demo_g1',
      name: `${myProfile.city} Pakistani Students`,
      type: 'city',
      description: `Local student community for Pakistani students living and studying in ${myProfile.city}.`,
      location: myProfile.city,
      country: myProfile.country,
      matchKey: myProfile.city,
      memberIds: [meId, 'demo_u1', 'demo_u2', 'demo_u3', 'demo_u4'],
      createdAt: hoursAgo(235),
      markRead: false, // Unread so it also highlights recent group activity if tested
      messages: [
        ['demo_u1', 'Assalam-o-Alaikum everyone! Just landed this week and settling into halls.', hoursAgo(195)],
        ['demo_u2', 'Welcome! Pick up a monthly bus pass at the travel kiosk, it saves a lot on campus trips.', hoursAgo(192)],
        ['demo_u3', 'Also grab a student discount card for the bus and rail app right away.', hoursAgo(170)],
        [meId, 'Thanks! Any halal grocery spots near the main bus route?', hoursAgo(166)],
        ['demo_u4', 'Al-Madina Halal Market on High Street has fresh meat, parathas, and spices.', hoursAgo(140)],
        ['demo_u1', 'Their Friday biryani boxes are so good during exam week.', hoursAgo(118)],
        ['demo_u3', 'Does anyone know how long local bank account verification took after the visa check?', hoursAgo(74)],
        ['demo_u2', 'Digital bank took two days once I uploaded my university enrollment letter.', hoursAgo(50)],
        ['demo_u4', 'We are doing a chai meetup near the park after Friday lectures if anyone wants to join.', hoursAgo(22)],
        ['demo_u1', 'Count me in! Has everyone figured out the night bus schedule back to halls?', hoursAgo(3)],
      ],
    },
    {
      id: 'demo_g2',
      name: `${myProfile.universityName} Society`,
      type: 'university',
      description: `Campus updates, society events, and course advice for students at ${myProfile.universityName}.`,
      location: myProfile.city,
      country: myProfile.country,
      matchKey: myProfile.universityName,
      memberIds: [meId, 'demo_u1', 'demo_u2', 'demo_u4'],
      createdAt: hoursAgo(220),
      markRead: true,
      messages: [
        ['demo_u4', 'Orientation week stands are in the main quad until 4 PM today.', hoursAgo(172)],
        ['demo_u1', 'Remember to bring your passport and admission letter to collect your student ID.', hoursAgo(170)],
        ['demo_u2', 'The campus pharmacy helped me register for local healthcare in 10 minutes.', hoursAgo(144)],
        ['demo_u1', 'Where is the quietest floor in the library for group study?', hoursAgo(122)],
        ['demo_u4', 'Level 3 east wing has bookable booths and warm water dispensers.', hoursAgo(96)],
        ['demo_u2', 'Does the campus canteen label halal chicken options clearly?', hoursAgo(72)],
        ['demo_u1', 'Yes, the green crescent sticker is on the sandwich bar and hot counter.', hoursAgo(54)],
        [meId, 'Just picked up my timetable and student bus pass, see you all tomorrow!', hoursAgo(42)],
      ],
    },
    {
      id: 'demo_g3',
      name: `Pakistani Students in ${myProfile.country}`,
      type: 'interest',
      description: `Country-wide Dastak group for visa renewals, winter tips, and travel across ${myProfile.country}.`,
      location: 'Nationwide',
      country: myProfile.country,
      matchKey: `Pakistani Students in ${myProfile.country}`,
      memberIds: [meId, 'demo_u1', 'demo_u3', 'demo_u5', 'demo_u6'],
      createdAt: hoursAgo(216),
      markRead: true,
      readMinutesAfterLast: 15,
      messages: [
        ['demo_u5', 'Anyone travelling to the capital next weekend for passport renewal?', hoursAgo(192)],
        ['demo_u3', 'Book your train tickets two weeks ahead, walk-up fares are almost double.', hoursAgo(188)],
        ['demo_u1', 'Keep digital scans of your visa decision letter and tenancy contract offline.', hoursAgo(164)],
        ['demo_u6', 'For pre-departure packing: bring a sturdy umbrella and waterproof trainers.', hoursAgo(142)],
        [meId, 'Are thermal layers better to buy here or back home?', hoursAgo(116)],
        ['demo_u5', 'Bring one pair from home and buy extra fleece jackets on student discount here.', hoursAgo(94)],
        ['demo_u3', 'Remember to set up two-factor authentication before changing your SIM card.', hoursAgo(70)],
        ['demo_u1', 'Great tip, almost got locked out of my university portal last term.', hoursAgo(66)],
        ['demo_u5', 'Safe travels to everyone arriving this weekend!', hoursAgo(48)],
      ],
    },
    {
      id: 'demo_g4',
      name: 'Halal Food & Flatshare',
      type: 'interest',
      description: 'Roommate searches, tenancy checks, halal takeout spots, and budget cooking tips.',
      location: myProfile.city,
      country: myProfile.country,
      matchKey: 'Halal Food & Flatshare',
      memberIds: [meId, 'demo_u2', 'demo_u3', 'demo_u4'],
      createdAt: hoursAgo(190),
      markRead: true,
      messages: [
        ['demo_u3', 'Inspect the heating and window seals before signing any private flat lease.', hoursAgo(168)],
        ['demo_u4', 'Also confirm council tax exemption letter eligibility from student services.', hoursAgo(144)],
        ['demo_u2', 'Found a 2-bed flat 15 minutes away by bus—DM if someone still needs a room.', hoursAgo(120)],
        ['demo_u3', 'Which halal butcher sells boneless karahi cuts?', hoursAgo(115)],
        ['demo_u4', 'Crescent Halal Foods near Central Station, opens till 8 PM.', hoursAgo(96)],
        ['demo_u2', 'Bulk rice and lentils there are half the supermarket price.', hoursAgo(78)],
        ['demo_u3', 'Always check that your tenancy deposit goes into a protected scheme.', hoursAgo(72)],
        [meId, 'Saved that checklist before viewing two flats on Saturday, thank you!', hoursAgo(60)],
      ],
    },
    {
      id: 'demo_g5',
      name: `${u2.city} Pakistani Students`,
      type: 'city',
      description: `City chat for Pakistani students studying around ${u2.city} (${u2.name}).`,
      location: u2.city,
      country: u2.country,
      matchKey: u2.city,
      memberIds: ['demo_u5', 'demo_u8'],
      createdAt: hoursAgo(168),
      markRead: true,
      messages: [
        ['demo_u5', `Welcome to the ${u2.city} group! Share bus routes and halal spots here.`, hoursAgo(144)],
        ['demo_u8', 'Tram line 2 stops right outside the science building.', hoursAgo(96)],
        ['demo_u5', 'Saturday chai meetup at Canal Cafe at 5 PM.', hoursAgo(50)],
      ],
    },
    {
      id: 'demo_g6',
      name: 'Tech, CV & Part-time Jobs',
      type: 'interest',
      description: 'Campus part-time shifts, CV reviews, summer internships, and graduate visa planning.',
      location: 'Nationwide',
      country: myProfile.country,
      matchKey: 'Tech, CV & Part-time Jobs',
      memberIds: ['demo_u1', 'demo_u4', 'demo_u5', 'demo_u6'],
      createdAt: hoursAgo(144),
      markRead: true,
      messages: [
        ['demo_u4', 'Campus library assistant roles open on Monday mornings—set a calendar alert.', hoursAgo(120)],
        ['demo_u1', 'Career services offers free 20-minute CV formatting clinics.', hoursAgo(96)],
        ['demo_u5', 'Keep weekly term-time hours strictly within your visa limit.', hoursAgo(72)],
      ],
    },
  ];

  const groups = [];
  const reads = [];

  for (const spec of groupsSpec) {
    assertDemoId(spec.id, 'group');
    const msgs = spec.messages.map(([senderId, text, timestamp], idx) => {
      const senderName =
        senderId === meId ? meName : (studentById.get(senderId)?.fullName || 'Student');
      return {
        id: `demo_m${idx + 1}`,
        data: {
          senderId,
          senderName,
          text,
          timestamp,
          hidden: false,
        },
      };
    });

    const last = msgs[msgs.length - 1].data;
    const isMyGroup = spec.memberIds.includes(meId);

    if (isMyGroup && spec.markRead && spec.readMinutesAfterLast) {
      const readMs = last.timestamp.toDate().getTime() + spec.readMinutesAfterLast * MS_PER_MINUTE;
      reads.push({
        id: `group_${spec.id}`,
        data: { time: admin.firestore.Timestamp.fromDate(new Date(readMs)) },
      });
    }

    groups.push({
      id: spec.id,
      data: {
        name: spec.name,
        type: spec.type,
        description: spec.description,
        location: spec.location,
        country: spec.country,
        matchKey: spec.matchKey,
        memberCount: spec.memberIds.length,
        memberIds: spec.memberIds,
        createdAt: spec.createdAt,
        lastMessage: last.text,
        lastSenderId: last.senderId,
        lastSenderName: last.senderName,
        lastMessageTime: last.timestamp,
      },
      messages: msgs,
    });
  }

  return { groups, reads };
}

function buildDirectChats(myProfile, studentById) {
  const meId = myProfile.uid;
  const meName = myProfile.fullName;

  const chatSpecs = [
    {
      peerId: 'demo_u1',
      unread: true, // Intentionally NO reads marker so unread badge shows in Chats
      messages: [
        ['demo_u1', 'Hey! Saw you are also at ' + myProfile.universityName + '.', hoursAgo(72)],
        [meId, 'Hi Ayesha! Yes, first week here—trying to sort everything out.', hoursAgo(70)],
        ['demo_u1', 'The student union welcome desk gives out free local city maps and SIM tips.', hoursAgo(48)],
        [meId, 'Picked up a SIM today, just figuring out the bus route to campus.', hoursAgo(45)],
        ['demo_u1', 'Bus 14 stops right behind the main library every 10 minutes.', hoursAgo(24)],
        [meId, 'Lifesaver, thank you!', hoursAgo(20)],
        ['demo_u1', 'Hey, did you manage to get your student rail discount sorted yet?', hoursAgo(2)],
      ],
    },
    {
      peerId: 'demo_u2',
      unread: false, // Last message from meId -> automatically read
      messages: [
        [meId, 'Assalam-o-Alaikum Bilal, how long did your bank account take to open?', hoursAgo(120)],
        ['demo_u2', 'Walaikum Assalam! Just two working days with my university status letter.', hoursAgo(118)],
        [meId, 'Did you need a stamped tenancy agreement or digital PDF?', hoursAgo(96)],
        ['demo_u2', 'My digital hall confirmation PDF worked fine on the mobile app.', hoursAgo(94)],
        ['demo_u2', 'Happy to walk you through the steps before lab tomorrow.', hoursAgo(72)],
        [meId, 'Sounds good, see you near the library at 3 PM!', hoursAgo(68)],
      ],
    },
    {
      peerId: 'demo_u3',
      unread: false, // Marked read explicitly via users/{uid}/reads/direct_{chatId}
      readMinutesAfterLast: 20,
      messages: [
        ['demo_u3', 'Hi! Are you going to the halal grocery trip this weekend?', hoursAgo(144)],
        [meId, 'Yes definitely, need to stock up on rice and masalas.', hoursAgo(142)],
        ['demo_u3', 'Let us take the Saturday morning bus around 11 AM so it is quieter.', hoursAgo(120)],
        [meId, 'Works for me! Does that shop accept student cards or debit?', hoursAgo(118)],
        ['demo_u3', 'Debit contactless works everywhere, no cash needed.', hoursAgo(116)],
        ['demo_u3', 'Also there is a bakery next door with fresh naan on Saturdays.', hoursAgo(98)],
        [meId, 'Sold! I will bring a couple of tote bags.', hoursAgo(96)],
        ['demo_u3', 'Awesome, let me know when you are near the main bus stop on Saturday.', hoursAgo(92)],
      ],
    },
  ];

  const chats = [];
  const reads = [];

  for (const spec of chatSpecs) {
    const peer = studentById.get(spec.peerId);
    const chatId = directChatId(meId, spec.peerId);
    const participants = [meId, spec.peerId].sort();

    const msgs = spec.messages.map(([senderId, text, timestamp], idx) => ({
      id: `demo_m${idx + 1}`,
      data: {
        senderId,
        senderName: senderId === meId ? meName : peer.fullName,
        text,
        timestamp,
        hidden: false,
      },
    }));

    const last = msgs[msgs.length - 1].data;

    if (!spec.unread && spec.readMinutesAfterLast) {
      const readMs = last.timestamp.toDate().getTime() + spec.readMinutesAfterLast * MS_PER_MINUTE;
      reads.push({
        id: `direct_${chatId}`,
        data: { time: admin.firestore.Timestamp.fromDate(new Date(readMs)) },
      });
    }

    chats.push({
      id: chatId,
      peerId: spec.peerId,
      data: {
        type: 'direct',
        participants,
        names: {
          [meId]: meName,
          [spec.peerId]: peer.fullName,
        },
        lastMessage: last.text,
        lastSenderId: last.senderId,
        lastSenderName: last.senderName,
        lastMessageTime: last.timestamp,
      },
      messages: msgs,
    });
  }

  return { chats, reads };
}

function buildQuestionsAndAnswers(myProfile, studentById) {
  const meId = myProfile.uid;
  const meName = myProfile.fullName;
  const country = myProfile.country;

  // 10 visible questions across VISA, HOUSING, JOBS, BANKING, GENERAL + 1 hidden question
  const specs = [
    {
      id: 'demo_q1',
      topic: 'VISA',
      authorId: 'demo_u1',
      createdAt: hoursAgo(220),
      title: `How do I share my digital visa status for a part-time job in ${country}?`,
      details: 'My employer asked for a right-to-work check before onboarding. Where do I generate the official share code from my student portal?',
      hidden: false,
      acceptedIndex: 0, // marks question resolved with acceptedAnswerId
      answers: [
        {
          id: 'demo_a1',
          authorId: 'demo_u4',
          createdAt: hoursAgo(215),
          text: 'Log in to the immigration portal with the passport linked to your eVisa, open "View and prove status", and select work verification to generate a temporary code.',
          upvotedBy: ['demo_u1', 'demo_u2', 'demo_u3'],
        },
        {
          id: 'demo_a2',
          authorId: 'demo_u2',
          createdAt: hoursAgo(210),
          text: 'Make sure your passport details in the portal match your current passport if you recently renewed it.',
          upvotedBy: ['demo_u1'],
        },
        {
          id: 'demo_a3',
          authorId: 'demo_u5',
          createdAt: hoursAgo(200),
          text: 'Save a PDF copy of your university term dates too, as HR often asks for it alongside the code.',
          upvotedBy: [],
        },
      ],
    },
    {
      id: 'demo_q2',
      topic: 'HOUSING',
      authorId: meId, // Authored by current user
      createdAt: hoursAgo(195),
      title: `What documents do landlords ask for when moving out of halls in ${myProfile.city}?`,
      details: 'Looking at shared flats for next semester and do not have a local guarantor. What alternatives usually work for international students?',
      hidden: false,
      acceptedIndex: -1, // Unresolved so the user can also test Accept Answer on their own question
      answers: [
        {
          id: 'demo_a4',
          authorId: 'demo_u3',
          createdAt: hoursAgo(190),
          text: 'Offer your university enrollment letter plus proof of scholarship or savings; many student agencies also accept 6-month rent upfront or a university-backed guarantor scheme.',
          upvotedBy: ['demo_u1', 'demo_u2'],
        },
        {
          id: 'demo_a5',
          authorId: 'demo_u4',
          createdAt: hoursAgo(182),
          text: 'Book a quick review with your student housing advice office before signing so they check deposit protection clauses.',
          upvotedBy: ['demo_u1'],
        },
      ],
    },
    {
      id: 'demo_q3',
      topic: 'JOBS',
      authorId: 'demo_u2',
      createdAt: hoursAgo(170),
      title: 'Where do students usually find flexible on-campus shifts during first year?',
      details: 'Trying to find 10-12 hours a week near campus without clashing with morning labs.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a6',
          authorId: 'demo_u4',
          createdAt: hoursAgo(164),
          text: 'Check the Student Union job board and campus careers portal on Mondays—student ambassador, library desk, and lab helper roles let you pick shifts around lectures.',
          upvotedBy: ['demo_u1', 'demo_u3'],
        },
        {
          id: 'demo_a7',
          authorId: 'demo_u5',
          createdAt: hoursAgo(155),
          text: 'IT helpdesk positions are great because you often get quiet study time during evening desk hours.',
          upvotedBy: ['demo_u2'],
        },
      ],
    },
    {
      id: 'demo_q4',
      topic: 'BANKING',
      authorId: 'demo_u3',
      createdAt: hoursAgo(150),
      title: `Digital bank vs high-street branch for receiving funds from Pakistan?`,
      details: 'Comparing monthly fees, debit card delivery time, and international wire transfers from family back home.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a8',
          authorId: 'demo_u1',
          createdAt: hoursAgo(144),
          text: 'A digital app bank opens within 48 hours for everyday card spending, while a high-street student account is handy if you ever need stamped bank statements for visas.',
          upvotedBy: ['demo_u2', 'demo_u4'],
        },
        {
          id: 'demo_a9',
          authorId: 'demo_u6',
          createdAt: hoursAgo(138),
          text: 'Request the official bank letter from your university student portal first so you do not get rejected for proof of address.',
          upvotedBy: [],
        },
      ],
    },
    {
      id: 'demo_q5',
      topic: 'GENERAL',
      authorId: 'demo_u4',
      createdAt: hoursAgo(125),
      title: 'Best winter jacket and waterproof shoes checklist before October rain starts?',
      details: 'Coming from Lahore so I am not used to sideways rain every morning on the walk to campus.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a10',
          authorId: 'demo_u5',
          createdAt: hoursAgo(120),
          text: 'A windproof outer shell with a hood beats a heavy non-waterproof coat. Layer a fleece underneath and wear waterproof ankle boots.',
          upvotedBy: ['demo_u1', 'demo_u3', 'demo_u6'],
        },
        {
          id: 'demo_a11',
          authorId: 'demo_u2',
          createdAt: hoursAgo(112),
          text: 'Grab a compact windproof umbrella that fits in your backpack—cheaper ones flip inside out on campus bridges.',
          upvotedBy: ['demo_u1'],
        },
        {
          id: 'demo_a12',
          authorId: 'demo_u3',
          createdAt: hoursAgo(105),
          text: 'A waterproof laptop sleeve inside your backpack is worth it.',
          upvotedBy: [],
        },
      ],
    },
    {
      id: 'demo_q6',
      topic: 'VISA',
      authorId: 'demo_u6',
      createdAt: hoursAgo(100),
      title: 'Can I travel home for winter break while waiting for a course extension?',
      details: 'Thinking of flying back for two weeks in December before the next term starts.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a13',
          authorId: 'demo_u5',
          createdAt: hoursAgo(92),
          text: 'Wait until any pending visa extension decision is issued before leaving, because travelling while an application is in progress usually withdraws the application.',
          upvotedBy: ['demo_u1', 'demo_u4'],
        },
      ],
    },
    {
      id: 'demo_q7',
      topic: 'HOUSING',
      authorId: 'demo_u1',
      createdAt: hoursAgo(80),
      title: 'Is utilities-included student housing worth the slightly higher monthly rent?',
      details: 'Comparing an all-bills studio vs splitting gas, electricity, and broadband in a 3-bed flat.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a14',
          authorId: 'demo_u4',
          createdAt: hoursAgo(74),
          text: 'In first year, bills-included saves huge headaches with heating spikes in January and setting up utility accounts without local credit history.',
          upvotedBy: ['demo_u3'],
        },
        {
          id: 'demo_a15',
          authorId: 'demo_u2',
          createdAt: hoursAgo(68),
          text: 'In a shared house with friends, paying metered bills plus splitting broadband is usually cheaper if everyone agrees on heating hours.',
          upvotedBy: ['demo_u1'],
        },
      ],
    },
    {
      id: 'demo_q8',
      topic: 'JOBS',
      authorId: 'demo_u5',
      createdAt: hoursAgo(56),
      title: 'Does an unpaid society treasurer role count towards weekly work-hour limits?',
      details: 'Want to volunteer for our campus Pakistan Society committee alongside a part-time cafe shift.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a16',
          authorId: 'demo_u4',
          createdAt: hoursAgo(48),
          text: 'Check your university visa compliance page carefully—voluntary work is treated differently from genuine unpaid charity volunteering, so keep total hours logged clearly.',
          upvotedBy: ['demo_u1', 'demo_u2'],
        },
      ],
    },
    {
      id: 'demo_q9',
      topic: 'BANKING',
      authorId: 'demo_u2',
      createdAt: hoursAgo(36),
      title: 'How to avoid high ATM cash withdrawal fees when using a Pakistani debit card?',
      details: 'Just arrived and waiting for my local bank card to show up in the post.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a17',
          authorId: 'demo_u3',
          createdAt: hoursAgo(32),
          text: 'Almost every bus, grocery store, and canteen takes contactless tap-to-pay, so avoid withdrawing cash at non-bank ATMs.',
          upvotedBy: ['demo_u1', 'demo_u4'],
        },
        {
          id: 'demo_a18',
          authorId: 'demo_u1',
          createdAt: hoursAgo(28),
          text: 'Enable mobile wallet tap on your phone as soon as your local bank approves your account—you can use it days before the plastic card arrives.',
          upvotedBy: ['demo_u2', 'demo_u5'],
        },
        {
          id: 'demo_a19',
          authorId: 'demo_u6',
          createdAt: hoursAgo(24),
          text: 'Notify your Pakistani bank for international travel mode first so transactions are not blocked.',
          upvotedBy: [],
        },
        {
          id: 'demo_a20',
          authorId: 'demo_u4',
          createdAt: hoursAgo(20),
          text: 'If asked on a terminal whether to charge in local currency or PKR, always pick local currency for a better conversion rate.',
          upvotedBy: ['demo_u3'],
        },
      ],
    },
    {
      id: 'demo_q10',
      topic: 'GENERAL',
      authorId: 'demo_u3',
      createdAt: hoursAgo(12),
      title: `Cheapest student SIM plans with good roaming and home calling minutes?`,
      details: 'Looking for a rolling 30-day SIM with no 12-month lock-in.',
      hidden: false,
      acceptedIndex: -1,
      answers: [
        {
          id: 'demo_a21',
          authorId: 'demo_u1',
          createdAt: hoursAgo(8),
          text: 'Monthly rolling eSIMs from budget student networks start around 10-15GB per month and can be cancelled anytime before summer travel.',
          upvotedBy: ['demo_u2', 'demo_u3'],
        },
        {
          id: 'demo_a22',
          authorId: 'demo_u5',
          createdAt: hoursAgo(4),
          text: 'Check indoor coverage inside campus lecture halls before committing to a long plan.',
          upvotedBy: [],
        },
      ],
    },
    {
      id: 'demo_q11',
      topic: 'VISA',
      authorId: 'demo_u4',
      createdAt: hoursAgo(10),
      title: '[Hidden demo item] Test question that should be filtered out in UI',
      details: 'This seeded question has hidden=true to verify ForumController skips moderated posts.',
      hidden: true,
      acceptedIndex: -1,
      answers: [],
    },
  ];

  const questions = [];
  const answers = [];

  for (const spec of specs) {
    assertDemoId(spec.id, 'question');
    const authorName =
      spec.authorId === meId ? meName : (studentById.get(spec.authorId)?.fullName || 'Student');

    let acceptedAnswerId = '';
    const resolved = spec.acceptedIndex >= 0 && spec.acceptedIndex < spec.answers.length;

    spec.answers.forEach((ans, idx) => {
      assertDemoId(ans.id, 'answer');
      const isAccepted = idx === spec.acceptedIndex;
      if (isAccepted) acceptedAnswerId = ans.id;
      const ansAuthorName =
        ans.authorId === meId ? meName : (studentById.get(ans.authorId)?.fullName || 'Student');

      answers.push({
        id: ans.id,
        data: {
          answerId: ans.id,
          questionId: spec.id,
          authorId: ans.authorId,
          authorName: ansAuthorName,
          authorVerified: true,
          text: ans.text,
          createdAt: ans.createdAt,
          upvotes: ans.upvotedBy.length,
          upvotedBy: ans.upvotedBy,
          accepted: isAccepted,
          hidden: false,
        },
      });
    });

    questions.push({
      id: spec.id,
      data: {
        questionId: spec.id,
        title: spec.title,
        details: spec.details,
        topics: [spec.topic],
        country,
        authorId: spec.authorId,
        authorName,
        createdAt: spec.createdAt,
        answerCount: spec.answers.length,
        resolved,
        acceptedAnswerId,
        hidden: spec.hidden,
      },
    });
  }

  return { questions, answers };
}

function buildResourceArticles(country) {
  const articles = [
    {
      id: 'demo_art1',
      title: `First-Week Visa & eVisa Check in ${country}`,
      summary: `Step-by-step arrival checklist for verifying your student visa status and university enrollment in ${country}.`,
      category: 'VISA',
      country,
      steps: [
        'Download digital copies of your passport ID page and visa decision letter before travelling.',
        'Attend your university international check-in slot with your original passport.',
        'Log in to the official immigration portal and check that your name and course dates are accurate.',
        'Keep a fresh share code or status PDF ready before applying for jobs or private housing.',
      ],
      content: `During your first week in ${country}, completing university right-to-study registration unlocks your campus ID card, timetable, and official enrollment letter. Complete this early so bank and healthcare registrations proceed without delay.`,
      lastReviewed: monthsAgo(1),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art2',
      title: 'Keeping Your Student Visa Compliant During Term & Breaks',
      summary: 'Key attendance, address update, and course-change rules every international student must track.',
      category: 'VISA',
      country,
      steps: [
        'Tap in for all mandatory lectures and labs using your campus card or attendance app.',
        'Update your residential address with both your university and immigration portal whenever you move.',
        'Ask the international visa office before dropping modules, deferring, or switching degree programmes.',
      ],
      content: `Universities sponsor student visas under strict attendance and progression guidelines. Notify student support immediately if illness or travel delays keep you off campus for more than a few days.`,
      lastReviewed: monthsAgo(3),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art3',
      title: 'Legacy Physical Permit Replacement Notes (Pre-eVisa Archive)',
      summary: 'Older guidance on physical residence card checks; verify current digital eVisa rules before relying on this.',
      category: 'VISA',
      country,
      steps: [
        'Check whether your immigration portal has already replaced older card expiry dates with an online eVisa.',
        'Never carry your original passport to daily classes once your digital proof-of-status link is active.',
        'Confirm airline digital-check requirements with your university advisor before winter travel.',
      ],
      content: `This guide covers older residence-card procedures from prior academic cycles. Because immigration portals in ${country} transitioned to digital status verification, always confirm current guidance on the official government portal.`,
      lastReviewed: monthsAgo(15), // > 12 months -> triggers "May be outdated" chip
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art4',
      title: 'University Halls vs Private Shared Flats: Rent & Deposits',
      summary: 'How to compare utility bills, contract length, and deposit protection before signing a lease.',
      category: 'HOUSING',
      country,
      steps: [
        'Compare total monthly cost including heating, electricity, water, and broadband.',
        'Check whether the contract runs 40 weeks or a full 51-week calendar year.',
        'Ensure any private security deposit is registered in an official government-approved protection scheme.',
        'Take dated photos of every room and meter reading on move-in day.',
      ],
      content: `First-year students often benefit from campus halls because utilities, Wi-Fi, and 24-hour reception are bundled. When moving to a private shared house in second year, have your university housing service review the contract before paying any holding fee.`,
      lastReviewed: monthsAgo(2),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art5',
      title: 'Finding a Reliable Roommate & Avoiding Rental Scams',
      summary: 'Red flags in online listings and safe viewing practices for Pakistani students moving cities.',
      category: 'HOUSING',
      country,
      steps: [
        'Never transfer a deposit or booking fee before viewing the room in person or via a live video tour.',
        'Verify the landlord or letting agency address and ask to see the draft tenancy agreement.',
        'Request your student exemption letter if local property taxes apply only to non-students.',
      ],
      content: `Scammers target newly arrived students on social media just before September intake. Stick to verified university accommodation boards, trusted student-society referrals, and accredited letting agencies.`,
      lastReviewed: monthsAgo(4),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art6',
      title: 'Opening Your First Student Bank Account Without Delay',
      summary: 'Documents needed for digital and high-street student accounts once you arrive.',
      category: 'BANKING',
      country,
      steps: [
        'Collect your official "Bank Intro Letter" or enrollment certificate from student services.',
        'Confirm your local halls or flat address matches the university system exactly.',
        'Apply via a mobile-first bank for quick tap-to-pay setup while waiting for a high-street branch card.',
        'Download monthly PDF statements immediately in case a visa or landlord asks later.',
      ],
      content: `Most students in ${country} operate cashless from day one using contactless debit cards and phone wallets. Setting up a local account early avoids repeated foreign currency fees on daily groceries and bus fares.`,
      lastReviewed: monthsAgo(1),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art7',
      title: 'Receiving Tuition & Living Transfers Safely from Pakistan',
      summary: 'Tips on IBAN details, reference numbers, and avoiding poor card conversion rates.',
      category: 'BANKING',
      country,
      steps: [
        'Always verify university fee portal bank details directly inside your official student account.',
        'Include your Student ID number in every transfer reference so accounts match your payment quickly.',
        'Choose local currency settlement when paying on international terminals rather than home-currency conversion.',
      ],
      content: `Cross-border bank wires can take 2 to 5 working days depending on intermediary banks. Send tuition instalments well ahead of registration deadlines and keep transfer receipts saved as PDFs.`,
      lastReviewed: monthsAgo(3),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art8',
      title: 'Part-Time Work Hour Limits & Campus Job Applications',
      summary: 'Understand term-time hour caps, national tax numbers, and where to look for student roles.',
      category: 'JOBS',
      country,
      steps: [
        'Check the exact weekly hour cap printed on your student visa decision letter.',
        'Remember that hours count Monday-to-Sunday across all employers combined.',
        'Register for your tax/social insurance identifier as soon as you start looking for paid work.',
        'Tailor a concise 1-page CV at your university careers centre before applying.',
      ],
      content: `On-campus roles such as library assistants, student ambassadors, and dining helpers are designed around exam timetables and respect student visa term limits automatically.`,
      lastReviewed: monthsAgo(2),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art9',
      title: 'Archived Seasonal Job Fair & Paper Tax Form Notes',
      summary: 'Outdated pre-digital onboarding guide; confirm current online tax & right-to-work processes.',
      category: 'JOBS',
      country,
      steps: [
        'Check your university careers portal for up-to-date employer fairs.',
        'Confirm whether your tax starter checklist is submitted online by your employer.',
      ],
      content: `This older guide dates back over a year and reflects paper starter checklists used by seasonal retail employers. Always confirm current digital onboarding and minimum wage rates before accepting an offer.`,
      lastReviewed: monthsAgo(18), // > 12 months -> triggers "May be outdated" chip
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art10',
      title: 'Registering with a Local Doctor (GP) & Campus Clinic',
      summary: 'Do not wait until you fall ill—register with a local medical practice during welcome week.',
      category: 'HEALTH',
      country,
      steps: [
        'Find the clinic covering your hall or flat postcode (often right on campus).',
        'Register online using your student ID, proof of local address, and passport.',
        'Bring prescriptions from Pakistan translated into generic medicine names if you take regular medication.',
      ],
      content: `Registration with a general medical practice is free for students covered by health surcharges or student insurance. Having an active registration makes urgent appointments and winter prescriptions fast.`,
      lastReviewed: monthsAgo(2),
      authorId: 'demo_admin',
    },
    {
      id: 'demo_art11',
      title: 'Pharmacies, Mental Wellbeing & Student Support Services',
      summary: 'Where to get quick over-the-counter advice, confidential counselling, and exam support.',
      category: 'HEALTH',
      country,
      steps: [
        'Ask a local pharmacist first for colds, seasonal allergies, or minor skin issues.',
        'Bookmark your university Student Wellbeing portal for free counselling and academic extensions.',
        'Save campus security and non-emergency medical advice numbers in your contacts.',
      ],
      content: `Moving abroad is exciting and occasionally overwhelming during dark winter months. Campus wellbeing teams, Muslim chaplaincies, and peer mentors offer confidential spaces whenever you need support.`,
      lastReviewed: monthsAgo(3),
      authorId: 'demo_admin',
    },
  ];

  articles.forEach((a) => assertDemoId(a.id, 'resourceArticle'));
  return articles;
}

async function batchWriteOps(db, ops) {
  const CHUNK_SIZE = 400;
  for (let i = 0; i < ops.length; i += CHUNK_SIZE) {
    const chunk = ops.slice(i, i + CHUNK_SIZE);
    const batch = db.batch();
    for (const op of chunk) {
      if (op.type === 'set') {
        batch.set(op.ref, op.data, op.options || {});
      } else if (op.type === 'delete') {
        batch.delete(op.ref);
      }
    }
    await batch.commit();
  }
}

async function runSeed(db, myProfile) {
  const extraUnis = pickExtraUniversities(myProfile.city);
  const myUniRef = db.collection('universities').doc(myProfile.universityId);
  const myUniSnap = await myUniRef.get();
  const createMyUni = !myUniSnap.exists;

  const students = buildDemoStudents(myProfile, extraUnis);
  const studentById = new Map(students.map((s) => [s.id, s.data]));

  const { groups, reads: groupReads } = buildGroupsAndMessages(myProfile, studentById, extraUnis);
  const { chats, reads: chatReads } = buildDirectChats(myProfile, studentById);
  const { questions, answers } = buildQuestionsAndAnswers(myProfile, studentById);
  const articles = buildResourceArticles(myProfile.country);

  const groupMsgCount = groups.reduce((acc, g) => acc + g.messages.length, 0);
  const chatMsgCount = chats.reduce((acc, c) => acc + c.messages.length, 0);
  const readMarkers = [...groupReads, ...chatReads];

  console.log('');
  console.log('Matched Student Profile:');
  console.log(`  UID             : ${myProfile.uid}`);
  console.log(`  Full Name       : ${myProfile.fullName}`);
  console.log(`  University      : ${myProfile.universityName} (id=${myProfile.universityId})`);
  console.log(`  City / Country  : ${myProfile.city}, ${myProfile.country}`);
  console.log('');
  console.log('Planned SEED writes (fixed IDs; set with merge, except own user doc untouched):');
  console.log(
    `  universities            : ${extraUnis.length + (createMyUni ? 1 : 0)} ` +
      `(${createMyUni ? `create missing "${myProfile.universityId}" + ` : `keep existing "${myProfile.universityId}", `}upsert 2 demo_unis)`
  );
  console.log(`  users (demo_u1..u8)     : ${students.length}`);
  console.log(`  groups (demo_g1..g6)    : ${groups.length} (${groups.filter((g) => g.data.memberIds.includes(myProfile.uid)).length} joined by you, 2 to Discover)`);
  console.log(`  groups/*/messages       : ${groupMsgCount}`);
  console.log(`  chats (3 direct chats)  : ${chats.length} (1 unread from ${studentById.get('demo_u1').fullName}, 2 read)`);
  console.log(`  chats/*/messages        : ${chatMsgCount}`);
  console.log(`  users/{uid}/reads       : ${readMarkers.length} (none created for unread conversations)`);
  console.log(`  questions               : ${questions.length} (10 visible across 5 topics + 1 hidden)`);
  console.log(`  answers                 : ${answers.length}`);
  console.log(`  resourceArticles        : ${articles.length} (5 categories, 2 older than 14 months)`);
  console.log('');

  const confirm = await promptLine('Type "yes" to write this demo data: ');
  if (confirm.trim() !== 'yes') {
    console.log('Cancelled. Nothing was written.');
    return;
  }

  const ops = [];

  if (createMyUni) {
    ops.push({
      type: 'set',
      ref: myUniRef,
      data: {
        name: myProfile.universityName,
        city: myProfile.city,
        country: myProfile.country,
        emailDomain: domainFromUniversityName(myProfile.universityName),
      },
      options: {},
    });
  }

  for (const u of extraUnis) {
    assertDemoId(u.id, 'university');
    ops.push({
      type: 'set',
      ref: db.collection('universities').doc(u.id),
      data: {
        name: u.name,
        city: u.city,
        country: u.country,
        emailDomain: u.emailDomain,
      },
      options: { merge: true },
    });
  }

  for (const s of students) {
    assertDemoId(s.id, 'user');
    ops.push({
      type: 'set',
      ref: db.collection('users').doc(s.id),
      data: s.data,
      options: { merge: true },
    });
  }

  for (const g of groups) {
    assertDemoId(g.id, 'group');
    const gRef = db.collection('groups').doc(g.id);
    ops.push({ type: 'set', ref: gRef, data: g.data, options: { merge: true } });
    for (const m of g.messages) {
      assertDemoId(m.id, 'group message');
      ops.push({ type: 'set', ref: gRef.collection('messages').doc(m.id), data: m.data, options: { merge: true } });
    }
  }

  for (const c of chats) {
    const cRef = db.collection('chats').doc(c.id);
    ops.push({ type: 'set', ref: cRef, data: c.data, options: { merge: true } });
    for (const m of c.messages) {
      assertDemoId(m.id, 'chat message');
      ops.push({ type: 'set', ref: cRef.collection('messages').doc(m.id), data: m.data, options: { merge: true } });
    }
  }

  for (const r of readMarkers) {
    ops.push({
      type: 'set',
      ref: db.collection('users').doc(myProfile.uid).collection('reads').doc(r.id),
      data: r.data,
      options: { merge: true },
    });
  }

  for (const q of questions) {
    assertDemoId(q.id, 'question');
    ops.push({ type: 'set', ref: db.collection('questions').doc(q.id), data: q.data, options: { merge: true } });
  }

  for (const a of answers) {
    assertDemoId(a.id, 'answer');
    ops.push({ type: 'set', ref: db.collection('answers').doc(a.id), data: a.data, options: { merge: true } });
  }

  for (const art of articles) {
    assertDemoId(art.id, 'resourceArticle');
    ops.push({ type: 'set', ref: db.collection('resourceArticles').doc(art.id), data: art, options: { merge: true } });
  }

  await batchWriteOps(db, ops);
  console.log(`Seed complete. Wrote/merged ${ops.length} Firestore document operations.`);
}

async function runClean(db, myProfile) {
  const demoCollections = ['universities', 'users', 'groups', 'questions', 'answers', 'resourceArticles'];
  const toDelete = []; // { label, ref }
  const summaryCounts = {};

  for (const col of demoCollections) {
    const snap = await db.collection(col).get();
    const ids = [];
    for (const doc of snap.docs) {
      if (!doc.id.startsWith('demo_')) continue;
      if (doc.id === myProfile.uid) continue; // extra safety: never delete user's own doc
      ids.push(doc.id);

      if (col === 'groups') {
        const msgSnap = await doc.ref.collection('messages').get();
        for (const mDoc of msgSnap.docs) {
          toDelete.push({ label: `groups/${doc.id}/messages/${mDoc.id}`, ref: mDoc.ref, col: 'groups/*/messages', id: mDoc.id });
        }
        summaryCounts['groups/*/messages'] = (summaryCounts['groups/*/messages'] || 0) + msgSnap.size;
      }

      toDelete.push({ label: `${col}/${doc.id}`, ref: doc.ref, col, id: doc.id });
    }
    summaryCounts[col] = ids.length;
  }

  // Clean direct chats created by seed (either starting with demo_ OR exact directChatId pairs with demo_u* participants)
  const chatSnap = await db.collection('chats').get();
  let chatCount = 0;
  let chatMsgCount = 0;
  for (const doc of chatSnap.docs) {
    const data = doc.data() || {};
    const participants = Array.isArray(data.participants) ? data.participants : [];
    const hasDemoParticipant = participants.some((p) => typeof p === 'string' && p.startsWith('demo_'));
    const isDemoDirectChat =
      doc.id.startsWith('demo_') ||
      (hasDemoParticipant &&
        participants.some((p) => p === myProfile.uid) &&
        participants.some((p) => doc.id === directChatId(myProfile.uid, p)));

    if (!isDemoDirectChat) continue;

    const msgSnap = await doc.ref.collection('messages').get();
    for (const mDoc of msgSnap.docs) {
      toDelete.push({ label: `chats/${doc.id}/messages/${mDoc.id}`, ref: mDoc.ref, col: 'chats/*/messages', id: mDoc.id });
    }
    chatMsgCount += msgSnap.size;
    toDelete.push({ label: `chats/${doc.id}`, ref: doc.ref, col: 'chats', id: doc.id });
    chatCount++;
  }
  summaryCounts.chats = chatCount;
  summaryCounts['chats/*/messages'] = chatMsgCount;

  // Clean demo read markers under users/{uid}/reads
  const readsSnap = await db.collection('users').doc(myProfile.uid).collection('reads').get();
  let readCount = 0;
  for (const doc of readsSnap.docs) {
    if (doc.id.startsWith('group_demo_') || (doc.id.startsWith('direct_') && doc.id.includes('demo_'))) {
      toDelete.push({ label: `users/${myProfile.uid}/reads/${doc.id}`, ref: doc.ref, col: 'reads', id: doc.id });
      readCount++;
    }
  }
  summaryCounts['users/{uid}/reads'] = readCount;

  console.log('');
  if (toDelete.length === 0) {
    console.log('No demo documents found to delete.');
    return;
  }

  console.log('IDs scheduled for deletion:');
  for (const item of toDelete) {
    console.log(`  - ${item.label}`);
  }

  console.log('');
  console.log('Deletion counts by collection:');
  for (const [col, count] of Object.entries(summaryCounts)) {
    console.log(`  ${col.padEnd(22)}: ${count}`);
  }
  console.log(`  TOTAL documents       : ${toDelete.length}`);
  console.log('');

  // Final hard safety check: refuse to delete non-demo_ docs in top-level demo collections
  for (const item of toDelete) {
    if (
      item.col !== 'chats' &&
      item.col !== 'chats/*/messages' &&
      item.col !== 'groups/*/messages' &&
      item.col !== 'reads' &&
      !item.id.startsWith('demo_')
    ) {
      throw new Error(`Safety abort: attempted to delete non-demo document ${item.label}`);
    }
  }

  const confirm = await promptLine('Type "yes" to permanently delete ONLY the listed demo documents: ');
  if (confirm.trim() !== 'yes') {
    console.log('Cancelled. Nothing was deleted.');
    return;
  }

  await batchWriteOps(
    db,
    toDelete.map((item) => ({ type: 'delete', ref: item.ref }))
  );
  console.log(`Clean complete. Deleted ${toDelete.length} demo document(s). Your own account was untouched.`);
}

async function resolveMyStudentProfile(auth, db, email) {
  let userRecord;
  try {
    userRecord = await auth.getUserByEmail(email);
  } catch (err) {
    if (err && err.code === 'auth/user-not-found') {
      console.error(`No Firebase Auth user found for "${email}". Please register in the app first.`);
      process.exit(1);
    }
    throw err;
  }

  const uid = userRecord.uid;
  const userDoc = await db.collection('users').doc(uid).get();
  if (!userDoc.exists) {
    console.error(`Found Auth user (${uid}), but Firestore document "users/${uid}" does not exist. Please register in the app first.`);
    process.exit(1);
  }

  const data = userDoc.data() || {};
  const universityId = data.universityId || '';
  const universityName = data.universityName || data.university || '';
  const city = data.city || '';
  const country = data.country || '';
  const fullName = data.fullName || userRecord.displayName || 'Student';

  if (!universityId || !universityName || !city || !country) {
    console.error(
      `Firestore document "users/${uid}" is missing student profile fields ` +
        `(universityId="${universityId}", universityName="${universityName}", city="${city}", country="${country}"). ` +
        `Please register a student account first.`
    );
    process.exit(1);
  }

  return { uid, fullName, universityId, universityName, city, country };
}

async function main() {
  let opts;
  try {
    opts = parseArgs(process.argv.slice(2));
  } catch (err) {
    console.error(`Argument error: ${err.message}`);
    printUsage();
    process.exit(1);
  }

  const serviceAccount = loadServiceAccount();
  const projectId = serviceAccount.project_id.trim();
  const expectedProject = opts.yesProject || DEFAULT_PROJECT_ID;

  console.log(`Service account project ID : ${projectId}`);
  if (projectId !== expectedProject) {
    console.error(
      `Project ID mismatch: key is for "${projectId}", expected "${expectedProject}". ` +
        `Stopping for safety. Pass --yes-project ${projectId} if you meant to target that project.`
    );
    process.exit(1);
  }

  const typedProject = await promptLine(`Type the project ID (${projectId}) to confirm: `);
  if (typedProject.trim() !== projectId) {
    console.log('Project ID did not match. Cancelled without touching Firestore.');
    return;
  }

  admin.initializeApp({
    credential: admin.credential.cert(serviceAccount),
    projectId,
  });

  const auth = admin.auth();
  const db = admin.firestore();

  const myProfile = await resolveMyStudentProfile(auth, db, opts.email);

  if (opts.clean) {
    await runClean(db, myProfile);
  } else {
    await runSeed(db, myProfile);
  }
}

main().catch((err) => {
  console.error('Seed script failed:', err && err.message ? err.message : err);
  process.exit(1);
});
