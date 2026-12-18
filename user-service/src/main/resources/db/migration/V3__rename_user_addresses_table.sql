DO $$
BEGIN
    IF to_regclass('public.user_addresses') IS NOT NULL
       AND to_regclass('public.user_address') IS NULL THEN
        ALTER TABLE public.user_addresses RENAME TO user_address;
        ALTER INDEX IF EXISTS public.idx_user_addresses_user_id RENAME TO idx_user_address_user_id;
        ALTER INDEX IF EXISTS public.idx_user_addresses_single_default RENAME TO idx_user_address_single_default;
    ELSIF to_regclass('public.user_addresses') IS NOT NULL
       AND to_regclass('public.user_address') IS NOT NULL THEN
        RAISE EXCEPTION 'Both user_addresses and user_address tables exist; resolve the duplicate tables before migrating';
    END IF;
END
$$;
