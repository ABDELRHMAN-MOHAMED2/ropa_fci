-- ============================================================================
-- Ropa - Row Level Security (companion file to schema.sql)
-- ----------------------------------------------------------------------------
-- Run AFTER schema.sql. Everything is deny-by-default: a table with RLS
-- enabled and no policy rejects all access.
--
-- Roles (from public.profiles.role, never from the client):
--   user        -> own rows only
--   admin       -> own brand + everything under it (brand owner dashboard)
--   super_admin -> everything (platform management, feature 11)
--
-- Helper public.ropa_role() is SECURITY DEFINER so policies can read the
-- caller's role without recursion on profiles.
-- ============================================================================

-- ---------------------------------------------------------------- helpers --
create or replace function public.ropa_role()
returns text
language sql
stable
security definer
set search_path = public
as $$
    select coalesce(
        (select role from public.profiles where id = auth.uid()),
        'user'
    );
$$;

create or replace function public.ropa_is_staff()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select public.ropa_role() in ('admin', 'super_admin');
$$;

-- True when the caller owns (or manages) a brand.
create or replace function public.owns_brand(p_brand_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.brands b
         where b.id = p_brand_id
           and (b.owner_id = auth.uid() or public.ropa_role() = 'super_admin')
    );
$$;

-- ============================================================================

-- profiles -------------------------------------------------------------------
alter table public.profiles enable row level security;

drop policy if exists profiles_select_own on public.profiles;
create policy profiles_select_own on public.profiles
    for select using (id = auth.uid() or public.ropa_role() = 'super_admin');

drop policy if exists profiles_update_own on public.profiles;
create policy profiles_update_own on public.profiles
    for update using (id = auth.uid())
    with check (id = auth.uid()
                -- users cannot escalate their own role
                and role = (select p.role from public.profiles p where p.id = auth.uid()));

-- Role promotion is done by service role / dashboard only (no insert policy:
-- the handle_new_user trigger runs as the function owner).

-- brands ----------------------------------------------------------------------
alter table public.brands enable row level security;

drop policy if exists brands_select_public on public.brands;
create policy brands_select_public on public.brands
    for select using (approved = true or owner_id = auth.uid()
                      or public.ropa_role() = 'super_admin');

drop policy if exists brands_insert_owner on public.brands;
create policy brands_insert_owner on public.brands
    for insert with check (owner_id = auth.uid() and public.ropa_role() in ('admin', 'super_admin'));

drop policy if exists brands_update_owner on public.brands;
create policy brands_update_owner on public.brands
    for update using (owner_id = auth.uid() or public.ropa_role() = 'super_admin')
    with check (owner_id = auth.uid() or public.ropa_role() = 'super_admin');

drop policy if exists brands_delete_admin on public.brands;
create policy brands_delete_admin on public.brands
    for delete using (public.ropa_role() = 'super_admin');

-- products -------------------------------------------------------------------
alter table public.products enable row level security;

drop policy if exists products_select on public.products;
create policy products_select on public.products
    for select using (
        status = 'approved'
        or public.owns_brand(brand_id)
        or public.ropa_role() = 'super_admin'
    );

drop policy if exists products_insert_owner on public.products;
create policy products_insert_owner on public.products
    for insert with check (public.owns_brand(brand_id));

drop policy if exists products_update_owner on public.products;
create policy products_update_owner on public.products
    for update using (public.owns_brand(brand_id))
    with check (public.owns_brand(brand_id));

drop policy if exists products_delete_owner on public.products;
create policy products_delete_owner on public.products
    for delete using (public.owns_brand(brand_id) or public.ropa_role() = 'super_admin');

-- favorites ------------------------------------------------------------------
alter table public.favorites enable row level security;

drop policy if exists favorites_all_own on public.favorites;
create policy favorites_all_own on public.favorites
    for all using (user_id = auth.uid()) with check (user_id = auth.uid());

-- cart -----------------------------------------------------------------------
alter table public.cart_items enable row level security;

drop policy if exists cart_all_own on public.cart_items;
create policy cart_all_own on public.cart_items
    for all using (user_id = auth.uid()) with check (user_id = auth.uid());

-- orders ---------------------------------------------------------------------
alter table public.orders enable row level security;

drop policy if exists orders_select_own on public.orders;
create policy orders_select_own on public.orders
    for select using (
        user_id = auth.uid()
        or public.ropa_role() = 'super_admin'
        -- brand owners see orders that contain their products
        or exists (
            select 1 from public.order_items oi
            join public.products p on p.id = oi.product_id
            join public.brands b on b.id = p.brand_id
            where oi.order_id = orders.id and b.owner_id = auth.uid()
        )
    );

drop policy if exists orders_insert_own on public.orders;
create policy orders_insert_own on public.orders
    for insert with check (user_id = auth.uid());

-- Status transitions (confirm / ship / deliver) are the brand owner's job.
drop policy if exists orders_update_staff on public.orders;
create policy orders_update_staff on public.orders
    for update using (
        user_id = auth.uid()                       -- cancel own order
        or public.ropa_is_staff()                  -- brand owner / super admin
    )
    with check (user_id = auth.uid() or public.ropa_is_staff());

-- order items / events follow their order ------------------------------------
alter table public.order_items enable row level security;

drop policy if exists order_items_select on public.order_items;
create policy order_items_select on public.order_items
    for select using (
        exists (select 1 from public.orders o where o.id = order_id
                and (o.user_id = auth.uid() or public.ropa_is_staff()))
    );

alter table public.order_events enable row level security;

drop policy if exists order_events_select on public.order_events;
create policy order_events_select on public.order_events
    for select using (
        exists (select 1 from public.orders o where o.id = order_id
                and (o.user_id = auth.uid() or public.ropa_is_staff()))
    );

-- reviews ---------------------------------------------------------------------
alter table public.reviews enable row level security;

drop policy if exists reviews_select on public.reviews;
create policy reviews_select on public.reviews
    for select using (true);   -- product reviews are public

drop policy if exists reviews_insert_own on public.reviews;
create policy reviews_insert_own on public.reviews
    for insert with check (
        user_id = auth.uid()
        and exists (select 1 from public.orders o
                     where o.user_id = auth.uid()
                       and o.status = 'delivered'
                       and exists (select 1 from public.order_items oi
                                    where oi.order_id = o.id
                                      and oi.product_id = reviews.product_id))
    );

drop policy if exists reviews_update_own on public.reviews;
create policy reviews_update_own on public.reviews
    for update using (user_id = auth.uid()) with check (user_id = auth.uid());

drop policy if exists reviews_delete_own on public.reviews;
create policy reviews_delete_own on public.reviews
    for delete using (user_id = auth.uid() or public.ropa_role() = 'super_admin');

-- ai usage / cache ------------------------------------------------------------
alter table public.ai_usage enable row level security;

drop policy if exists ai_usage_own on public.ai_usage;
create policy ai_usage_own on public.ai_usage
    for select using (user_id = auth.uid() or public.ropa_role() = 'super_admin');

-- Only the backend (service role) writes counters; no client insert policy.

alter table public.ai_cache enable row level security;

drop policy if exists ai_cache_read on public.ai_cache;
create policy ai_cache_read on public.ai_cache
    for select using (auth.uid() is not null);
-- writes: service role only (bypasses RLS by design).

-- consents ---------------------------------------------------------------------
alter table public.consents enable row level security;

drop policy if exists consents_own on public.consents;
create policy consents_own on public.consents
    for all using (user_id = auth.uid()) with check (user_id = auth.uid());
