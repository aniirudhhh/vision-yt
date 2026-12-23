create table if not exists public.watch_parties (
    id uuid primary key default gen_random_uuid(),
    code text not null unique check (code ~ '^[A-HJ-NP-Z2-9]{6}$'),
    host_user_id uuid not null references auth.users(id) on delete cascade,
    video_id text not null check (video_id ~ '^[A-Za-z0-9_-]{11}$'),
    title text not null default '',
    author text not null default '',
    thumbnail text not null default '',
    duration_ms bigint not null default 0 check (duration_ms >= 0),
    seq bigint not null default 1,
    paused boolean not null default false,
    position_ms bigint not null default 0 check (position_ms >= 0),
    rate real not null default 1 check (rate >= 0.25 and rate <= 3),
    state_at timestamptz not null default clock_timestamp(),
    created_at timestamptz not null default clock_timestamp(),
    expires_at timestamptz not null default (clock_timestamp() + interval '12 hours'),
    ended_at timestamptz,
    max_members integer not null default 8 check (max_members between 2 and 8)
);

create table if not exists public.watch_party_members (
    party_id uuid not null references public.watch_parties(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    display_name text not null check (char_length(display_name) between 1 and 24),
    joined_at timestamptz not null default clock_timestamp(),
    last_seen_at timestamptz not null default clock_timestamp(),
    primary key (party_id, user_id)
);

create index if not exists watch_party_members_recent_idx
    on public.watch_party_members (party_id, last_seen_at desc);
create index if not exists watch_parties_expiry_idx
    on public.watch_parties (expires_at)
    where ended_at is null;

create table if not exists public.watch_party_messages (
    id uuid primary key default gen_random_uuid(),
    party_id uuid not null references public.watch_parties(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    display_name text not null,
    body text not null check (char_length(body) between 1 and 500),
    created_at timestamptz not null default clock_timestamp()
);

create index if not exists watch_party_messages_recent_idx
    on public.watch_party_messages (party_id, created_at desc);
create index if not exists watch_party_messages_retention_idx
    on public.watch_party_messages (created_at);

alter table public.watch_parties enable row level security;
alter table public.watch_party_members enable row level security;
alter table public.watch_party_messages enable row level security;
revoke all on public.watch_parties, public.watch_party_members, public.watch_party_messages from anon, authenticated;

create or replace function public._watch_party_snapshot(p_party_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_party public.watch_parties%rowtype;
begin
    select * into v_party
    from public.watch_parties
    where id = p_party_id
      and ended_at is null
      and expires_at > clock_timestamp();

    if not found then
        return jsonb_build_object('error', 'party_not_found');
    end if;

    return jsonb_build_object(
        'party', jsonb_build_object(
            'id', v_party.id::text,
            'code', v_party.code,
            'host_user_id', v_party.host_user_id::text,
            'video_id', v_party.video_id,
            'title', v_party.title,
            'author', v_party.author,
            'thumbnail', v_party.thumbnail,
            'duration_ms', v_party.duration_ms,
            'seq', v_party.seq,
            'paused', v_party.paused,
            'position_ms', v_party.position_ms,
            'rate', v_party.rate,
            'state_at_ms', (extract(epoch from v_party.state_at) * 1000)::bigint
        ),
        'members', coalesce(
            (
                select jsonb_agg(
                    jsonb_build_object(
                        'id', m.user_id::text,
                        'display_name', m.display_name,
                        'is_host', m.user_id = v_party.host_user_id
                    )
                    order by m.joined_at
                )
                from public.watch_party_members m
                where m.party_id = v_party.id
                  and m.last_seen_at > clock_timestamp() - interval '90 seconds'
            ),
            '[]'::jsonb
        ),
        'member_id', auth.uid()::text,
        'server_time_ms', (extract(epoch from clock_timestamp()) * 1000)::bigint
    );
end;
$$;

create or replace function public.watch_party_create(
    p_display_name text,
    p_video_id text,
    p_title text,
    p_author text,
    p_thumbnail text,
    p_duration_ms bigint,
    p_position_ms bigint,
    p_paused boolean,
    p_rate real
)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
    v_party_id uuid := gen_random_uuid();
    v_code text;
    v_alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    v_attempt integer;
    v_created boolean := false;
begin
    delete from public.watch_parties
    where ended_at < clock_timestamp() - interval '1 day'
       or (ended_at is null and expires_at < clock_timestamp() - interval '1 day');

    if v_user_id is null then
        return jsonb_build_object('error', 'auth_required');
    end if;
    if char_length(trim(coalesce(p_display_name, ''))) not between 1 and 24 then
        return jsonb_build_object('error', 'invalid_name');
    end if;
    if coalesce(p_video_id, '') !~ '^[A-Za-z0-9_-]{11}$' then
        return jsonb_build_object('error', 'invalid_video');
    end if;
    if coalesce(p_duration_ms, 0) < 0 or coalesce(p_position_ms, 0) < 0
       or coalesce(p_rate, 1) < 0.25 or coalesce(p_rate, 1) > 3 then
        return jsonb_build_object('error', 'invalid_state');
    end if;

    for v_attempt in 1..10 loop
        select string_agg(
            substr(v_alphabet, (get_byte(uuid_send(gen_random_uuid()), i) % 32) + 1, 1),
            '' order by i
        )
        into v_code
        from generate_series(0, 5) as digits(i);

        begin
            insert into public.watch_parties (
                id, code, host_user_id, video_id, title, author, thumbnail,
                duration_ms, position_ms, paused, rate
            ) values (
                v_party_id, v_code, v_user_id, p_video_id, left(coalesce(p_title, ''), 200),
                left(coalesce(p_author, ''), 120), left(coalesce(p_thumbnail, ''), 1000),
                coalesce(p_duration_ms, 0), coalesce(p_position_ms, 0),
                coalesce(p_paused, false), coalesce(p_rate, 1)
            );
            v_created := true;
            exit;
        exception when unique_violation then
            v_created := false;
        end;
    end loop;

    if not v_created then
        return jsonb_build_object('error', 'rate_limited');
    end if;

    insert into public.watch_party_members (party_id, user_id, display_name)
    values (v_party_id, v_user_id, trim(p_display_name));
    return public._watch_party_snapshot(v_party_id);
end;
$$;

create or replace function public.watch_party_join(p_code text, p_display_name text)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
    v_party public.watch_parties%rowtype;
    v_code text := upper(regexp_replace(coalesce(p_code, ''), '[^A-Za-z0-9]', '', 'g'));
    v_member_count integer;
begin
    if v_user_id is null then
        return jsonb_build_object('error', 'auth_required');
    end if;
    if char_length(trim(coalesce(p_display_name, ''))) not between 1 and 24 then
        return jsonb_build_object('error', 'invalid_name');
    end if;

    select * into v_party
    from public.watch_parties
    where code = v_code
      and ended_at is null
      and expires_at > clock_timestamp()
    for update;

    if not found then
        return jsonb_build_object('error', 'party_not_found');
    end if;

    if not exists (
        select 1
        from public.watch_party_members
        where party_id = v_party.id
          and user_id = v_party.host_user_id
          and last_seen_at > clock_timestamp() - interval '90 seconds'
    ) then
        update public.watch_parties
        set ended_at = clock_timestamp()
        where id = v_party.id;
        return jsonb_build_object('error', 'party_ended');
    end if;

    delete from public.watch_party_members
    where party_id = v_party.id
      and user_id <> v_party.host_user_id
      and last_seen_at < clock_timestamp() - interval '90 seconds';

    select count(*) into v_member_count
    from public.watch_party_members
    where party_id = v_party.id;

    if not exists (
        select 1 from public.watch_party_members
        where party_id = v_party.id and user_id = v_user_id
    ) and v_member_count >= v_party.max_members then
        return jsonb_build_object('error', 'party_full');
    end if;

    insert into public.watch_party_members (party_id, user_id, display_name)
    values (v_party.id, v_user_id, trim(p_display_name))
    on conflict (party_id, user_id) do update
        set display_name = excluded.display_name,
            last_seen_at = clock_timestamp();

    update public.watch_parties
    set expires_at = clock_timestamp() + interval '2 hours'
    where id = v_party.id;

    return public._watch_party_snapshot(v_party.id);
end;
$$;

create or replace function public.watch_party_heartbeat(p_party_id uuid, p_display_name text)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
    v_host_id uuid;
begin
    if v_user_id is null then
        return jsonb_build_object('error', 'auth_required');
    end if;
    if char_length(trim(coalesce(p_display_name, ''))) not between 1 and 24 then
        return jsonb_build_object('error', 'invalid_name');
    end if;

    select host_user_id into v_host_id
    from public.watch_parties
    where id = p_party_id
      and ended_at is null
      and expires_at > clock_timestamp()
    for update;

    if not found then
        return jsonb_build_object('error', 'party_not_found');
    end if;
    if v_user_id <> v_host_id and not exists (
        select 1
        from public.watch_party_members
        where party_id = p_party_id
          and user_id = v_host_id
          and last_seen_at > clock_timestamp() - interval '90 seconds'
    ) then
        update public.watch_parties
        set ended_at = clock_timestamp()
        where id = p_party_id;
        return jsonb_build_object('error', 'party_ended');
    end if;

    update public.watch_party_members
    set display_name = trim(p_display_name),
        last_seen_at = clock_timestamp()
    where party_id = p_party_id and user_id = v_user_id;

    if not found then
        return jsonb_build_object('error', 'not_member');
    end if;

    update public.watch_parties
    set expires_at = clock_timestamp() + interval '2 hours'
    where id = p_party_id and ended_at is null;

    return public._watch_party_snapshot(p_party_id);
end;
$$;

create or replace function public.watch_party_update_playback(
    p_party_id uuid,
    p_video_id text,
    p_title text,
    p_author text,
    p_thumbnail text,
    p_duration_ms bigint,
    p_position_ms bigint,
    p_paused boolean,
    p_rate real
)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
begin
    if v_user_id is null then
        return jsonb_build_object('error', 'auth_required');
    end if;
    if coalesce(p_video_id, '') !~ '^[A-Za-z0-9_-]{11}$' then
        return jsonb_build_object('error', 'invalid_video');
    end if;
    if coalesce(p_duration_ms, 0) < 0 or coalesce(p_position_ms, 0) < 0
       or coalesce(p_rate, 1) < 0.25 or coalesce(p_rate, 1) > 3 then
        return jsonb_build_object('error', 'invalid_state');
    end if;
    if not exists (
        select 1 from public.watch_party_members
        where party_id = p_party_id and user_id = v_user_id
    ) then
        return jsonb_build_object('error', 'not_member');
    end if;

    update public.watch_parties
    set video_id = p_video_id,
        title = left(coalesce(p_title, ''), 200),
        author = left(coalesce(p_author, ''), 120),
        thumbnail = left(coalesce(p_thumbnail, ''), 1000),
        duration_ms = coalesce(p_duration_ms, 0),
        position_ms = coalesce(p_position_ms, 0),
        paused = coalesce(p_paused, false),
        rate = coalesce(p_rate, 1),
        seq = seq + 1,
        state_at = clock_timestamp(),
        expires_at = clock_timestamp() + interval '2 hours'
    where id = p_party_id
      and host_user_id = v_user_id
      and ended_at is null
      and expires_at > clock_timestamp();

    if not found then
        return jsonb_build_object('error', 'not_host');
    end if;

    return public._watch_party_snapshot(p_party_id);
end;
$$;

create or replace function public.watch_party_leave(p_party_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
    v_host_id uuid;
begin
    select host_user_id into v_host_id
    from public.watch_parties
    where id = p_party_id and ended_at is null;

    if not found then
        return jsonb_build_object('error', 'party_not_found');
    end if;
    if not exists (
        select 1 from public.watch_party_members
        where party_id = p_party_id and user_id = v_user_id
    ) then
        return jsonb_build_object('error', 'not_member');
    end if;
    if v_user_id = v_host_id then
        return public.watch_party_end(p_party_id);
    end if;

    delete from public.watch_party_members
    where party_id = p_party_id and user_id = v_user_id;
    return public._watch_party_snapshot(p_party_id);
end;
$$;

create or replace function public.watch_party_end(p_party_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
begin
    update public.watch_parties
    set ended_at = clock_timestamp()
    where id = p_party_id
      and host_user_id = v_user_id
      and ended_at is null;

    if not found then
        return jsonb_build_object('error', 'not_host');
    end if;

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.watch_party_chat_history(p_party_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
begin
    if v_user_id is null or not exists (
        select 1
        from public.watch_party_members m
        join public.watch_parties p on p.id = m.party_id
        where m.party_id = p_party_id
          and m.user_id = v_user_id
          and p.ended_at is null
          and p.expires_at > clock_timestamp()
    ) then
        return jsonb_build_object('error', 'not_member');
    end if;

    delete from public.watch_party_messages
    where party_id = p_party_id
      and created_at < clock_timestamp() - interval '7 days';

    return jsonb_build_object(
        'messages',
        coalesce(
            (
                select jsonb_agg(recent.message order by recent.created_at, recent.id)
                from (
                    select
                        m.id,
                        m.created_at,
                        jsonb_build_object(
                            'id', m.id::text,
                            'party_id', m.party_id::text,
                            'member_id', m.user_id::text,
                            'display_name', m.display_name,
                            'body', m.body,
                            'created_at_ms', (extract(epoch from m.created_at) * 1000)::bigint
                        ) as message
                    from public.watch_party_messages m
                    where m.party_id = p_party_id
                      and m.created_at >= clock_timestamp() - interval '7 days'
                    order by m.created_at desc, m.id desc
                    limit 100
                ) recent
            ),
            '[]'::jsonb
        )
    );
end;
$$;

create or replace function public.watch_party_send_message(
    p_party_id uuid,
    p_body text
)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_user_id uuid := auth.uid();
    v_display_name text;
    v_body text := btrim(coalesce(p_body, ''));
    v_message public.watch_party_messages%rowtype;
begin
    if v_user_id is null then
        return jsonb_build_object('error', 'not_member');
    end if;
    if char_length(v_body) not between 1 and 500 then
        return jsonb_build_object('error', 'invalid_message');
    end if;

    select m.display_name
    into v_display_name
    from public.watch_party_members m
    join public.watch_parties p on p.id = m.party_id
    where m.party_id = p_party_id
      and m.user_id = v_user_id
      and p.ended_at is null
      and p.expires_at > clock_timestamp();

    if not found then
        return jsonb_build_object('error', 'not_member');
    end if;

    perform pg_advisory_xact_lock(hashtext(p_party_id::text), hashtext(v_user_id::text));
    if exists (
        select 1
        from public.watch_party_messages m
        where m.party_id = p_party_id
          and m.user_id = v_user_id
          and m.created_at > clock_timestamp() - interval '1 second'
    ) then
        return jsonb_build_object('error', 'rate_limited');
    end if;

    delete from public.watch_party_messages
    where created_at < clock_timestamp() - interval '7 days';

    insert into public.watch_party_messages (party_id, user_id, display_name, body)
    values (p_party_id, v_user_id, v_display_name, v_body)
    returning * into v_message;

    return jsonb_build_object(
        'message', jsonb_build_object(
            'id', v_message.id::text,
            'party_id', v_message.party_id::text,
            'member_id', v_message.user_id::text,
            'display_name', v_message.display_name,
            'body', v_message.body,
            'created_at_ms', (extract(epoch from v_message.created_at) * 1000)::bigint
        )
    );
end;
$$;

revoke all on function public._watch_party_snapshot(uuid) from public, anon, authenticated;
revoke all on function public.watch_party_chat_history(uuid) from public, anon, authenticated;
revoke all on function public.watch_party_send_message(uuid, text) from public, anon, authenticated;

create or replace function public._can_access_watch_party_topic()
returns boolean
language sql
security definer
set search_path = public, auth, pg_temp
as $$
    select exists (
        select 1
        from public.watch_party_members m
        join public.watch_parties p on p.id = m.party_id
        where p.id::text = split_part(realtime.topic(), ':', 2)
          and split_part(realtime.topic(), ':', 1) = 'watch-party'
          and m.user_id = auth.uid()
          and (
              (p.ended_at is null and p.expires_at > clock_timestamp())
              or p.ended_at > clock_timestamp() - interval '30 seconds'
          )
    );
$$;
revoke all on function public._can_access_watch_party_topic() from public, anon;
grant execute on function public._can_access_watch_party_topic() to authenticated;

revoke all on function public.watch_party_create(text, text, text, text, text, bigint, bigint, boolean, real) from public, anon;
revoke all on function public.watch_party_join(text, text) from public, anon;
revoke all on function public.watch_party_heartbeat(uuid, text) from public, anon;
revoke all on function public.watch_party_update_playback(uuid, text, text, text, text, bigint, bigint, boolean, real) from public, anon;
revoke all on function public.watch_party_leave(uuid) from public, anon;
revoke all on function public.watch_party_end(uuid) from public, anon;
grant execute on function public.watch_party_chat_history(uuid) to authenticated;
grant execute on function public.watch_party_send_message(uuid, text) to authenticated;
grant execute on function public.watch_party_create(text, text, text, text, text, bigint, bigint, boolean, real) to authenticated;
grant execute on function public.watch_party_join(text, text) to authenticated;
grant execute on function public.watch_party_heartbeat(uuid, text) to authenticated;
grant execute on function public.watch_party_update_playback(uuid, text, text, text, text, bigint, bigint, boolean, real) to authenticated;
grant execute on function public.watch_party_leave(uuid) to authenticated;
grant execute on function public.watch_party_end(uuid) to authenticated;

drop policy if exists "party members can receive realtime" on realtime.messages;
create policy "party members can receive realtime"
    on realtime.messages for select to authenticated
    using ((select public._can_access_watch_party_topic()));

drop policy if exists "party members can send realtime" on realtime.messages;
create policy "party members can send realtime"
    on realtime.messages for insert to authenticated
    with check ((select public._can_access_watch_party_topic()));
