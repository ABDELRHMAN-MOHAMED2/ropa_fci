-- ============================================================================
-- Ropa - DEV/TEST seed (example only)
-- ----------------------------------------------------------------------------
-- This file is a TEMPLATE on purpose: no real password is committed to the
-- repository. Copy it to `seed.sql` (git-ignored) and substitute your own
-- value before running it in the Supabase SQL editor:
--
--     copy supabase\seed.example.sql  supabase\seed.sql
--     # edit seed.sql, replace  ${SEED_PASSWORD}  with a strong password
--     # run seed.sql in the Supabase dashboard -> SQL editor
--
-- The three demo logins match the ones documented in README.md (dev only):
--   superadmin@ropa.com / admin@ropa.com / user@ropa.com
--
-- Roles are written straight into public.profiles (RLS never lets a client
-- self-promote; this script runs as the SQL editor / service role).
-- ============================================================================

do $$
declare
    v_password text := '${SEED_PASSWORD}';   -- <- replace me (never commit it)
    v_uid uuid;
begin
    ------------------------------------------------------------------ user --
    insert into auth.users (instance_id, id, aud, role, email,
                            encrypted_password, email_confirmed_at,
                            raw_app_meta_data, raw_user_meta_data,
                            created_at, updated_at)
    values ('00000000-0000-0000-0000-000000000000', gen_random_uuid(), 'authenticated',
            'authenticated', 'user@ropa.com', crypt(v_password, gen_salt('bf')),
            now(), '{"provider":"email","providers":["email"]}'::jsonb,
            '{"name":"Demo Shopper"}'::jsonb, now(), now())
    returning id into v_uid;

    insert into public.profiles (id, name, role)
    values (v_uid, 'Demo Shopper', 'user')
    on conflict (id) do update set role = 'excluded.role';

    ----------------------------------------------------------------- admin --
    insert into auth.users (instance_id, id, aud, role, email,
                            encrypted_password, email_confirmed_at,
                            raw_app_meta_data, raw_user_meta_data,
                            created_at, updated_at)
    values ('00000000-0000-0000-0000-000000000000', gen_random_uuid(), 'authenticated',
            'authenticated', 'admin@ropa.com', crypt(v_password, gen_salt('bf')),
            now(), '{"provider":"email","providers":["email"]}'::jsonb,
            '{"name":"Demo Brand Owner"}'::jsonb, now(), now())
    returning id into v_uid;

    insert into public.profiles (id, name, role)
    values (v_uid, 'Demo Brand Owner', 'admin')
    on conflict (id) do update set role = 'excluded.role';

    ----------------------------------------------------------- super admin --
    insert into auth.users (instance_id, id, aud, role, email,
                            encrypted_password, email_confirmed_at,
                            raw_app_meta_data, raw_user_meta_data,
                            created_at, updated_at)
    values ('00000000-0000-0000-0000-000000000000', gen_random_uuid(), 'authenticated',
            'authenticated', 'superadmin@ropa.com', crypt(v_password, gen_salt('bf')),
            now(), '{"provider":"email","providers":["email"]}'::jsonb,
            '{"name":"Demo Operations"}'::jsonb, now(), now())
    returning id into v_uid;

    insert into public.profiles (id, name, role)
    values (v_uid, 'Demo Operations', 'super_admin')
    on conflict (id) do update set role = 'excluded.role';
end;
$$;

-- Sample catalog so Home/Listing/Compare are not empty on first run
-- (delete freely - it is demo data, not part of the schema).
do $$
declare
    v_owner uuid;
    v_brand uuid;
begin
    select id into v_owner from public.profiles where role = 'admin' limit 1;
    if v_owner is null then
        raise notice 'no admin profile yet - skipping sample catalog';
        return;
    end if;

    insert into public.brands (owner_id, slug, name, name_en, bio, city,
                               approved, featured, policy_shipping, policy_returns)
    values (v_owner, 'nour-atelier', 'نور أتيليه', 'Nour Atelier',
            'Handmade pieces from downtown Cairo.', 'Cairo',
            true, true,
            'Shipping across Egypt in 2-4 business days.',
            'Exchanges accepted within 14 days with the original receipt.')
    returning id into v_brand;

    insert into public.products (brand_id, name, name_en, description,
                                 price_egp, old_price_egp, image_urls, category,
                                 gender, sizes, colors, stock, status)
    values
        (v_brand, 'قميص كتان', 'Linen Shirt', 'Breathable linen, relaxed fit.',
         899.00, 1099.00, '[]'::jsonb, 'tops', 'unisex',
         '["S","M","L","XL"]'::jsonb, '["Sand","Olive"]'::jsonb, 25, 'approved'),
        (v_brand, 'بنطلون واسع', 'Wide Trousers', 'High-waist wide leg.',
         1150.00, null, '[]'::jsonb, 'bottoms', 'women',
         '["36","38","40"]'::jsonb, '["Black","Cream"]'::jsonb, 14, 'approved'),
        (v_brand, 'جاكيت مشمع', 'Matte Jacket', 'Water-repellent matte shell.',
         2450.00, 2900.00, '[]'::jsonb, 'outerwear', 'unisex',
         '["M","L"]'::jsonb, '["Plum"]'::jsonb, 6, 'approved');
end;
$$;
