-- ============================================================
-- HostelCare — Initial Seed Data for Supabase SQL Editor
-- Run 3rd in Supabase Dashboard -> SQL Editor (optional demo data)
-- Password for ALL seeded demo accounts: HostelCare@123
-- ============================================================

DO $$
DECLARE
    v_pwd_hash CONSTANT VARCHAR(255) := '$2a$10$LdNuDE.LViQPf8GT8V9ejeGkXZU4OIHSQh6FleG5ndEkb1u1c7eAq';
    v_hostel_id UUID;
    v_warden_a_id UUID;
    v_warden_b_id UUID;
    v_mess_mgr_id UUID;
    v_block_a_id UUID;
    v_block_b_id UUID;
    v_target_block_id UUID;
    v_room_number VARCHAR(20);
    v_room_id UUID;
    v_student_id UUID;
    v_i INT;
    v_first_names TEXT[] := ARRAY['Aarav', 'Vivaan', 'Aditya', 'Vihaan', 'Arjun', 'Sai', 'Reyansh', 'Ayaan', 'Krishna', 'Ishaan'];
    v_last_names TEXT[] := ARRAY['Patel', 'Singh', 'Gupta', 'Reddy', 'Nair', 'Iyer', 'Shah', 'Joshi', 'Menon', 'Rao'];
    v_student_email VARCHAR(255);
BEGIN
    -- 1. Admin
    INSERT INTO "users" ("email", "password_hash", "role", "first_name", "last_name", "phone", "is_email_verified")
    VALUES ('admin@college.edu', v_pwd_hash, 'ADMIN', 'System', 'Admin', '9000000001', true)
    ON CONFLICT ("email") DO NOTHING;

    -- 2. Hostel
    INSERT INTO "hostels" ("name", "code", "address")
    VALUES ('Main Hostel', 'MH-1', 'College Campus, Main Road')
    ON CONFLICT ("code") DO NOTHING;

    SELECT "id" INTO v_hostel_id FROM "hostels" WHERE "code" = 'MH-1';

    -- 3. Wardens
    INSERT INTO "users" ("email", "password_hash", "role", "first_name", "last_name", "phone", "is_email_verified")
    VALUES
        ('warden.blocka@college.edu', v_pwd_hash, 'WARDEN', 'Rajesh', 'Kumar', '9000000002', true),
        ('warden.blockb@college.edu', v_pwd_hash, 'WARDEN', 'Priya', 'Sharma', '9000000003', true)
    ON CONFLICT ("email") DO NOTHING;

    SELECT "id" INTO v_warden_a_id FROM "users" WHERE "email" = 'warden.blocka@college.edu';
    SELECT "id" INTO v_warden_b_id FROM "users" WHERE "email" = 'warden.blockb@college.edu';

    -- 4. Mess Manager
    INSERT INTO "users" ("email", "password_hash", "role", "first_name", "last_name", "phone", "is_email_verified")
    VALUES ('mess.blocka@college.edu', v_pwd_hash, 'MESS_MANAGER', 'Anil', 'Verma', '9000000004', true)
    ON CONFLICT ("email") DO NOTHING;

    SELECT "id" INTO v_mess_mgr_id FROM "users" WHERE "email" = 'mess.blocka@college.edu';

    -- 5. Maintenance Staff
    INSERT INTO "users" ("email", "password_hash", "role", "first_name", "last_name", "phone", "is_email_verified")
    VALUES
        ('staff.plumber@college.edu', v_pwd_hash, 'STAFF', 'Ramesh', 'Das', '9000000005', true),
        ('staff.electrician@college.edu', v_pwd_hash, 'STAFF', 'Sunil', 'Yadav', '9000000006', true)
    ON CONFLICT ("email") DO NOTHING;

    -- 6. Blocks
    INSERT INTO "blocks" ("hostel_id", "name", "code", "warden_id", "mess_manager_id")
    VALUES
        (v_hostel_id, 'Block A', 'MH1-A', v_warden_a_id, v_mess_mgr_id),
        (v_hostel_id, 'Block B', 'MH1-B', v_warden_b_id, NULL)
    ON CONFLICT ("code") DO UPDATE
    SET
        "warden_id" = EXCLUDED."warden_id",
        "mess_manager_id" = COALESCE(EXCLUDED."mess_manager_id", "blocks"."mess_manager_id");

    SELECT "id" INTO v_block_a_id FROM "blocks" WHERE "code" = 'MH1-A';
    SELECT "id" INTO v_block_b_id FROM "blocks" WHERE "code" = 'MH1-B';

    -- 7. Rooms (10 per block)
    FOR v_i IN 1..10 LOOP
        INSERT INTO "rooms" ("block_id", "room_number", "floor", "capacity")
        VALUES (v_block_a_id, 'A-' || (100 + v_i)::text, CEIL(v_i / 5.0)::int, 2)
        ON CONFLICT ("block_id", "room_number") DO NOTHING;

        INSERT INTO "rooms" ("block_id", "room_number", "floor", "capacity")
        VALUES (v_block_b_id, 'B-' || (200 + v_i)::text, CEIL(v_i / 5.0)::int, 2)
        ON CONFLICT ("block_id", "room_number") DO NOTHING;
    END LOOP;

    -- 8. Students & Room Allocations (5 in Block A, 5 in Block B)
    FOR v_i IN 1..10 LOOP
        v_student_email := 'student' || v_i::text || '@college.edu';

        INSERT INTO "users" ("email", "password_hash", "role", "first_name", "last_name", "phone", "is_email_verified")
        VALUES (
            v_student_email,
            v_pwd_hash,
            'STUDENT',
            v_first_names[v_i],
            v_last_names[v_i],
            '90000' || LPAD((9 + v_i)::text, 5, '0'),
            true
        )
        ON CONFLICT ("email") DO NOTHING;

        SELECT "id" INTO v_student_id FROM "users" WHERE "email" = v_student_email;

        IF v_i <= 5 THEN
            v_target_block_id := v_block_a_id;
            v_room_number := 'A-' || (100 + v_i)::text;
        ELSE
            v_target_block_id := v_block_b_id;
            v_room_number := 'B-' || (200 + (v_i - 5))::text;
        END IF;

        SELECT "id" INTO v_room_id
        FROM "rooms"
        WHERE "block_id" = v_target_block_id AND "room_number" = v_room_number;

        INSERT INTO "user_room_allocations" ("user_id", "room_id", "block_id", "is_active")
        VALUES (v_student_id, v_room_id, v_target_block_id, true)
        ON CONFLICT ("user_id", "is_active") DO NOTHING;
    END LOOP;

    -- 9. Today's Mess Menu for Block A
    INSERT INTO "mess_menus" ("block_id", "menu_date", "meal_type", "items", "created_by")
    VALUES
        (v_block_a_id, CURRENT_DATE, 'BREAKFAST', '["Idli", "Sambar", "Chutney", "Tea", "Banana"]'::jsonb, v_mess_mgr_id),
        (v_block_a_id, CURRENT_DATE, 'LUNCH', '["Rice", "Dal", "Paneer Butter Masala", "Roti", "Salad", "Curd"]'::jsonb, v_mess_mgr_id),
        (v_block_a_id, CURRENT_DATE, 'SNACKS', '["Samosa", "Tea", "Biscuits"]'::jsonb, v_mess_mgr_id),
        (v_block_a_id, CURRENT_DATE, 'DINNER', '["Rice", "Rajma", "Roti", "Mixed Veg", "Kheer"]'::jsonb, v_mess_mgr_id)
    ON CONFLICT ("block_id", "menu_date", "meal_type") DO UPDATE
    SET "items" = EXCLUDED."items";
END $$;
