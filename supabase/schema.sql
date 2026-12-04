-- ============================================================================
-- Ropa - Supabase schema (PostgreSQL / PostgREST)
-- ----------------------------------------------------------------------------
-- Free-tier friendly: everything below runs on the Supabase Free plan.
-- Companion file: rls.sql (row level security). Run order:
--   1. schema.sql
--   2. rls.sql
--   3. seed.example.sql  (dev/test accounts only - see README.md)
--
-- Design notes:
--   * Roles: 'user' | 'admin' (brand owner) | 'super_admin'.
--     The role always lives here (profiles.role) - the app never invents it.
--   * Money is stored as numeric(12,2) EGP, never floats.
--   * jsonb columns keep flexible arrays (images, sizes, colors) without
--     extra tables; PostgREST returns them as JSON.
--   * Nothing here depends on a paid Supabase feature.
-- ============================================================================

create extension if not exists "pgcrypto";

-- ---------------------------------------------------------------- profiles --
create table if not exists public.profiles (
    id            uuid primary key references auth.users (id) on delete cascade,
    name          text        not null default '',
    phone         text,
    role          text        not null default 'user'
                  check (role in ('user', 'admin', 'super_admin')),
    -- Style onboarding survey answers (feature 2) + optional preferences.
    style_profile jsonb       not null default '{}'::jsonb,
    locale        text        not null default 'ar',
    avatar_url    text,
    -- Monthly AI attempts budget ("3 AI attempts / month" from the design).
    ai_attempts_used int      not null default 0,
    ai_attempts_month text    not null default to_char(now(), 'YYYY-MM'),
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now()
);

comment on table public.profiles is
    'One row per auth user. Source of truth for role-based access.';

-- ------------------------------------------------------------------ brands --
create table if not exists public.brands (
    id            uuid primary key default gen_random_uuid(),
    owner_id      uuid not null references public.profiles (id) on delete cascade,
    slug          text not null unique,
    name          text not null,
    name_en       text,
    bio           text,
    logo_url      text,
    cover_url     text,
    city          text,
    -- Contact options on the brand profile (feature 4).
    phone         text,
    whatsapp      text,
    email         text,
    instagram     text,
    tiktok        text,
    website       text,
    -- Seller policy pages (feature 9) - rendered as rich text in-app.
    policy_shipping text,
    policy_returns  text,
    policy_privacy  text,
    -- Approved by super admin before appearing in Discover.
    approved      boolean not null default false,
    featured      boolean not null default false,
    rating        numeric(3, 2) not null default 0,
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now()
);

create index if not exists brands_owner_idx on public.brands (owner_id);
create index if not exists brands_approved_idx on public.brands (approved);

-- --------------------------------------------------------------- products --
create table if not exists public.products (
    id            uuid primary key default gen_random_uuid(),
    brand_id      uuid not null references public.brands (id) on delete cascade,
    name          text not null,
    name_en       text,
    description   text,
    price_egp     numeric(12, 2) not null check (price_egp >= 0),
    old_price_egp numeric(12, 2) check (old_price_egp is null or old_price_egp >= price_egp),
    image_urls    jsonb not null default '[]'::jsonb,
    category      text not null default 'other',
    gender        text not null default 'unisex'
                  check (gender in ('men', 'women', 'unisex', 'kids')),
    sizes         jsonb not null default '[]'::jsonb,
    colors        jsonb not null default '[]'::jsonb,
    stock         int not null default 0 check (stock >= 0),
    rating        numeric(3, 2) not null default 0,
    review_count  int not null default 0,
    status        text not null default 'pending'
                  check (status in ('pending', 'approved', 'rejected')),
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now()
);

create index if not exists products_brand_idx on public.products (brand_id);
create index if not exists products_status_idx on public.products (status);
create index if not exists products_category_idx on public.products (category);

-- -------------------------------------------------------------- favorites --
-- Server-side copy of favorites so the list survives reinstall; the app also
-- keeps a Room mirror for offline reads (feature 5).
create table if not exists public.favorites (
    user_id     uuid not null references public.profiles (id) on delete cascade,
    product_id  uuid not null references public.products (id) on delete cascade,
    created_at  timestamptz not null default now(),
    primary key (user_id, product_id)
);

create index if not exists favorites_user_idx on public.favorites (user_id);

-- ------------------------------------------------------------------- cart --
create table if not exists public.cart_items (
    id         uuid primary key default gen_random_uuid(),
    user_id    uuid not null references public.profiles (id) on delete cascade,
    product_id uuid not null references public.products (id) on delete cascade,
    size       text,
    color      text,
    quantity   int not null default 1 check (quantity > 0),
    price_egp  numeric(12, 2) not null check (price_egp >= 0),
    created_at timestamptz not null default now(),
    unique (user_id, product_id, size, color)
);

create index if not exists cart_items_user_idx on public.cart_items (user_id);

-- ----------------------------------------------------------------- orders --
create table if not exists public.orders (
    id             uuid primary key default gen_random_uuid(),
    user_id        uuid not null references public.profiles (id) on delete cascade,
    status         text not null default 'pending'
                   check (status in ('pending', 'confirmed', 'in_progress',
                                     'shipped', 'delivered', 'canceled')),
    total_egp      numeric(12, 2) not null check (total_egp >= 0),
    item_count     int not null default 0 check (item_count >= 0),
    address_line   text not null default '',
    city           text not null default '',
    phone          text not null default '',
    payment_method text not null default 'cash'
                   check (payment_method in ('card', 'cash')),
    carrier        text,
    tracking_url   text,
    placed_at      timestamptz not null default now(),
    updated_at     timestamptz not null default now()
);

create index if not exists orders_user_idx on public.orders (user_id, placed_at desc);

-- Status timeline shown on the Order tracking screen (feature 7).
create table if not exists public.order_events (
    id         uuid primary key default gen_random_uuid(),
    order_id   uuid not null references public.orders (id) on delete cascade,
    status     text not null,
    note       text,
    created_at timestamptz not null default now()
);

create index if not exists order_events_order_idx on public.order_events (order_id, created_at);

create table if not exists public.order_items (
    id         uuid primary key default gen_random_uuid(),
    order_id   uuid not null references public.orders (id) on delete cascade,
    product_id uuid references public.products (id) on delete set null,
    name       text not null,
    image_url  text,
    size       text,
    color      text,
    quantity   int not null check (quantity > 0),
    price_egp  numeric(12, 2) not null check (price_egp >= 0)
);

create index if not exists order_items_order_idx on public.order_items (order_id);

-- ---------------------------------------------------------------- reviews --
create table if not exists public.reviews (
    id         uuid primary key default gen_random_uuid(),
    product_id uuid not null references public.products (id) on delete cascade,
    user_id    uuid not null references public.profiles (id) on delete cascade,
    rating     int not null check (rating between 1 and 5),
    body       text,
    created_at timestamptz not null default now(),
    unique (product_id, user_id)
);

create index if not exists reviews_product_idx on public.reviews (product_id);

-- --------------------------------------------------------------- ai usage --
-- Authoritative counter for the "3 AI attempts / month" quota (feature 8).
-- The app mirrors it in Room for offline display; this table wins on conflict.
create table if not exists public.ai_usage (
    user_id    uuid not null references public.profiles (id) on delete cascade,
    month_key  text not null,               -- 'YYYY-MM'
    attempts   int not null default 0 check (attempts >= 0),
    updated_at timestamptz not null default now(),
    primary key (user_id, month_key)
);

-- Short-lived cache for the thin AI proxy (feature 8) - keeps model calls
-- cheap by reusing identical prompts within a day.
create table if not exists public.ai_cache (
    prompt_hash text primary key,
    response    jsonb not null,
    created_at  timestamptz not null default now()
);

create index if not exists ai_cache_created_idx on public.ai_cache (created_at);

-- ------------------------------------------------------------ preferences --
-- Consent-aware analytics wrapper (feature 12): Firebase + Clarity only run
-- after the user opts in; the decision is stored here.
create table if not exists public.consents (
    user_id   uuid primary key references public.profiles (id) on delete cascade,
    analytics boolean not null default false,
    reclarity  boolean not null default false,
    updated_at timestamptz not null default now()
);

-- ============================================================================
-- Triggers
-- ============================================================================

-- New auth user -> profile row (role defaults to 'user'; admin/super_admin
-- are promoted from the dashboard, never by self-signup).
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.profiles (id, name)
    values (new.id, coalesce(new.raw_user_meta_data ->> 'name', ''))
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- updated_at maintenance.
create or replace function public.touch_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists profiles_touch on public.profiles;
create trigger profiles_touch before update on public.profiles
    for each row execute function public.touch_updated_at();

drop trigger if exists brands_touch on public.brands;
create trigger brands_touch before update on public.brands
    for each row execute function public.touch_updated_at();

drop trigger if exists products_touch on public.products;
create trigger products_touch before update on public.products
    for each row execute function public.touch_updated_at();

drop trigger if exists orders_touch on public.orders;
create trigger orders_touch before update on public.orders
    for each row execute function public.touch_updated_at();

-- Reviews -> product rating rollup.
create or replace function public.recalc_product_rating()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    update public.products p
       set rating = coalesce((select round(avg(r.rating)::numeric, 2)
                                from public.reviews r
                               where r.product_id = p.id), 0),
           review_count = (select count(*) from public.reviews r
                            where r.product_id = p.id)
     where p.id = coalesce(new.product_id, old.product_id);
    return coalesce(new, old);
end;
$$;

drop trigger if exists reviews_recalc on public.reviews;
create trigger reviews_recalc
    after insert or update or delete on public.reviews
    for each row execute function public.recalc_product_rating();

-- Order status change -> append to the tracking timeline.
create or replace function public.append_order_event()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if tg_op = 'INSERT' or new.status is distinct from old.status then
        insert into public.order_events (order_id, status)
        values (new.id, new.status);
    end if;
    return new;
end;
$$;

drop trigger if exists orders_event on public.orders;
create trigger orders_event
    after insert or update on public.orders
    for each row execute function public.append_order_event();

-- Placing an order snapshots items out of the cart and decrements stock.
create or replace function public.checkout_cart()
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_order_id uuid;
    v_total numeric(12, 2);
    v_count int;
begin
    select coalesce(sum(price_egp * quantity), 0), coalesce(sum(quantity), 0)
      into v_total, v_count
      from public.cart_items
     where user_id = auth.uid();

    if v_count = 0 then
        raise exception 'cart_empty';
    end if;

    insert into public.orders (user_id, total_egp, item_count, address_line, city, phone, payment_method)
    values (auth.uid(), v_total, v_count, '', '', '',
            case when current_setting('request.jwt.claims', true)::jsonb ->> 'payment' = 'card'
                 then 'card' else 'cash' end)
    returning id into v_order_id;

    insert into public.order_items (order_id, product_id, name, image_url, size, color, quantity, price_egp)
    select v_order_id, c.product_id, p.name, p.image_urls ->> 0,
           c.size, c.color, c.quantity, c.price_egp
      from public.cart_items c
      join public.products p on p.id = c.product_id
     where c.user_id = auth.uid();

    update public.products p
       set stock = p.stock - c.quantity
      from public.cart_items c
     where p.id = c.product_id
       and c.user_id = auth.uid()
       and p.stock >= c.quantity;

    delete from public.cart_items where user_id = auth.uid();
end;
$$;
