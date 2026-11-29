"use strict";
// ============================================================
// HostelCare — Database Seed Script
// Creates: 1 admin, 2 wardens, 1 mess manager, 2 staff, 10 students
//          1 hostel → 2 blocks → 10 rooms each → student allocations
// ============================================================
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const client_1 = require("@prisma/client");
const bcryptjs_1 = __importDefault(require("bcryptjs"));
const prisma = new client_1.PrismaClient();
const BCRYPT_ROUNDS = 10; // lighter for seed speed
const DEFAULT_PASSWORD = 'HostelCare@123'; // dev only
async function hashPassword(plain) {
    return bcryptjs_1.default.hash(plain, BCRYPT_ROUNDS);
}
async function main() {
    // eslint-disable-next-line no-console
    console.log('🌱 Seeding HostelCare database…\n');
    const passwordHash = await hashPassword(DEFAULT_PASSWORD);
    // ── 1. Admin ──────────────────────────────────────────
    const admin = await prisma.user.upsert({
        where: { email: 'admin@college.edu' },
        update: {},
        create: {
            email: 'admin@college.edu',
            passwordHash,
            role: client_1.Role.ADMIN,
            firstName: 'System',
            lastName: 'Admin',
            phone: '9000000001',
            isEmailVerified: true,
        },
    });
    // eslint-disable-next-line no-console
    console.log(`  ✅ Admin: ${admin.email} (${admin.id})`);
    // ── 2. Hostel ─────────────────────────────────────────
    const hostel = await prisma.hostel.upsert({
        where: { code: 'MH-1' },
        update: {},
        create: {
            name: 'Main Hostel',
            code: 'MH-1',
            address: 'College Campus, Main Road',
        },
    });
    // eslint-disable-next-line no-console
    console.log(`  ✅ Hostel: ${hostel.name} (${hostel.id})`);
    // ── 3. Wardens ────────────────────────────────────────
    const warden1 = await prisma.user.upsert({
        where: { email: 'warden.blocka@college.edu' },
        update: {},
        create: {
            email: 'warden.blocka@college.edu',
            passwordHash,
            role: client_1.Role.WARDEN,
            firstName: 'Rajesh',
            lastName: 'Kumar',
            phone: '9000000002',
            isEmailVerified: true,
        },
    });
    const warden2 = await prisma.user.upsert({
        where: { email: 'warden.blockb@college.edu' },
        update: {},
        create: {
            email: 'warden.blockb@college.edu',
            passwordHash,
            role: client_1.Role.WARDEN,
            firstName: 'Priya',
            lastName: 'Sharma',
            phone: '9000000003',
            isEmailVerified: true,
        },
    });
    // eslint-disable-next-line no-console
    console.log(`  ✅ Wardens: ${warden1.email}, ${warden2.email}`);
    // ── 4. Mess Manager ───────────────────────────────────
    const messManager = await prisma.user.upsert({
        where: { email: 'mess.blocka@college.edu' },
        update: {},
        create: {
            email: 'mess.blocka@college.edu',
            passwordHash,
            role: client_1.Role.MESS_MANAGER,
            firstName: 'Anil',
            lastName: 'Verma',
            phone: '9000000004',
            isEmailVerified: true,
        },
    });
    // eslint-disable-next-line no-console
    console.log(`  ✅ Mess Manager: ${messManager.email}`);
    // ── 5. Staff ──────────────────────────────────────────
    const staff1 = await prisma.user.upsert({
        where: { email: 'staff.plumber@college.edu' },
        update: {},
        create: {
            email: 'staff.plumber@college.edu',
            passwordHash,
            role: client_1.Role.STAFF,
            firstName: 'Ramesh',
            lastName: 'Das',
            phone: '9000000005',
            isEmailVerified: true,
        },
    });
    const staff2 = await prisma.user.upsert({
        where: { email: 'staff.electrician@college.edu' },
        update: {},
        create: {
            email: 'staff.electrician@college.edu',
            passwordHash,
            role: client_1.Role.STAFF,
            firstName: 'Sunil',
            lastName: 'Yadav',
            phone: '9000000006',
            isEmailVerified: true,
        },
    });
    // eslint-disable-next-line no-console
    console.log(`  ✅ Staff: ${staff1.email}, ${staff2.email}`);
    // ── 6. Blocks (with warden & mess manager) ────────────
    const blockA = await prisma.block.upsert({
        where: { code: 'MH1-A' },
        update: { wardenId: warden1.id, messManagerId: messManager.id },
        create: {
            hostelId: hostel.id,
            name: 'Block A',
            code: 'MH1-A',
            wardenId: warden1.id,
            messManagerId: messManager.id,
        },
    });
    const blockB = await prisma.block.upsert({
        where: { code: 'MH1-B' },
        update: { wardenId: warden2.id },
        create: {
            hostelId: hostel.id,
            name: 'Block B',
            code: 'MH1-B',
            wardenId: warden2.id,
        },
    });
    // eslint-disable-next-line no-console
    console.log(`  ✅ Blocks: ${blockA.code}, ${blockB.code}`);
    // ── 7. Rooms (10 per block) ───────────────────────────
    const roomsA = [];
    const roomsB = [];
    for (let i = 1; i <= 10; i++) {
        const roomA = await prisma.room.upsert({
            where: { blockId_number: { blockId: blockA.id, number: `A-${100 + i}` } },
            update: {},
            create: {
                blockId: blockA.id,
                number: `A-${100 + i}`,
                floor: Math.ceil(i / 5),
                capacity: 2,
            },
        });
        roomsA.push(roomA);
        const roomB = await prisma.room.upsert({
            where: { blockId_number: { blockId: blockB.id, number: `B-${200 + i}` } },
            update: {},
            create: {
                blockId: blockB.id,
                number: `B-${200 + i}`,
                floor: Math.ceil(i / 5),
                capacity: 2,
            },
        });
        roomsB.push(roomB);
    }
    // eslint-disable-next-line no-console
    console.log(`  ✅ Rooms: ${roomsA.length} in Block A, ${roomsB.length} in Block B`);
    // ── 8. Students (10 total, 5 per block) ───────────────
    const studentNames = [
        { first: 'Aarav', last: 'Patel' },
        { first: 'Vivaan', last: 'Singh' },
        { first: 'Aditya', last: 'Gupta' },
        { first: 'Vihaan', last: 'Reddy' },
        { first: 'Arjun', last: 'Nair' },
        { first: 'Sai', last: 'Iyer' },
        { first: 'Reyansh', last: 'Shah' },
        { first: 'Ayaan', last: 'Joshi' },
        { first: 'Krishna', last: 'Menon' },
        { first: 'Ishaan', last: 'Rao' },
    ];
    for (let i = 0; i < 10; i++) {
        const student = await prisma.user.upsert({
            where: { email: `student${i + 1}@college.edu` },
            update: {},
            create: {
                email: `student${i + 1}@college.edu`,
                passwordHash,
                role: client_1.Role.STUDENT,
                firstName: studentNames[i].first,
                lastName: studentNames[i].last,
                phone: `90000${String(10 + i).padStart(5, '0')}`,
                isEmailVerified: true,
            },
        });
        const isBlockA = i < 5;
        const block = isBlockA ? blockA : blockB;
        const room = isBlockA ? roomsA[i] : roomsB[i - 5];
        await prisma.userRoomAllocation.upsert({
            where: { userId_isActive: { userId: student.id, isActive: true } },
            update: {},
            create: {
                userId: student.id,
                roomId: room.id,
                blockId: block.id,
                isActive: true,
            },
        });
    }
    // eslint-disable-next-line no-console
    console.log('  ✅ Students: 10 created and allocated to rooms');
    // ── 9. Sample Mess Menu (today) ───────────────────────
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const meals = [
        { type: client_1.MealType.BREAKFAST, items: ['Idli', 'Sambar', 'Chutney', 'Tea', 'Banana'] },
        { type: client_1.MealType.LUNCH, items: ['Rice', 'Dal', 'Paneer Butter Masala', 'Roti', 'Salad', 'Curd'] },
        { type: client_1.MealType.SNACKS, items: ['Samosa', 'Tea', 'Biscuits'] },
        { type: client_1.MealType.DINNER, items: ['Rice', 'Rajma', 'Roti', 'Mixed Veg', 'Kheer'] },
    ];
    for (const meal of meals) {
        await prisma.messMenu.upsert({
            where: {
                blockId_menuDate_mealType: {
                    blockId: blockA.id,
                    menuDate: today,
                    mealType: meal.type,
                },
            },
            update: { items: meal.items },
            create: {
                blockId: blockA.id,
                menuDate: today,
                mealType: meal.type,
                items: meal.items,
                createdBy: messManager.id,
            },
        });
    }
    // eslint-disable-next-line no-console
    console.log("  ✅ Mess Menu: Today's 4 meals for Block A\n");
    // ── Summary ───────────────────────────────────────────
    // eslint-disable-next-line no-console
    console.log('┌─────────────────────────────────────────────┐');
    // eslint-disable-next-line no-console
    console.log('│            🌱 SEED COMPLETE                 │');
    // eslint-disable-next-line no-console
    console.log('├─────────────────────────────────────────────┤');
    // eslint-disable-next-line no-console
    console.log('│  All users: password = HostelCare@123       │');
    // eslint-disable-next-line no-console
    console.log('│  Admin:     admin@college.edu               │');
    // eslint-disable-next-line no-console
    console.log('│  Wardens:   warden.blocka@college.edu       │');
    // eslint-disable-next-line no-console
    console.log('│             warden.blockb@college.edu       │');
    // eslint-disable-next-line no-console
    console.log('│  Mess Mgr:  mess.blocka@college.edu         │');
    // eslint-disable-next-line no-console
    console.log('│  Staff:     staff.plumber@college.edu       │');
    // eslint-disable-next-line no-console
    console.log('│             staff.electrician@college.edu   │');
    // eslint-disable-next-line no-console
    console.log('│  Students:  student1..10@college.edu        │');
    // eslint-disable-next-line no-console
    console.log('└─────────────────────────────────────────────┘');
}
main()
    .catch((e) => {
    // eslint-disable-next-line no-console
    console.error('❌ Seed failed:', e);
    process.exit(1);
})
    .finally(async () => {
    await prisma.$disconnect();
});
//# sourceMappingURL=seed.js.map