# Watch Party Supabase setup

1. Create a Supabase project for NuvioYT.
2. In **Authentication → Sign In / Providers**, enable **Anonymous Sign-Ins**. Users do not need email or password accounts.
3. Open **SQL Editor**, paste and run [`watch_party.sql`](./watch_party.sql).
4. In the project settings, copy the **Project URL** and the **publishable key** (or legacy `anon` key). Do not use the `service_role` key in the Android app.
5. Add these values to the root `local.properties` file (alongside its existing Android SDK entry):

   ```properties
   supabase.url=https://YOUR_PROJECT_REF.supabase.co
   supabase.publishableKey=YOUR_PUBLISHABLE_KEY
   ```

6. Sync Gradle and build the app. The party entry is in the player’s **More** menu.

The SQL limits rooms to eight members, uses six-character invite codes, removes inactive members from the roster after 90 seconds, and expires idle rooms after two hours. Realtime authorization is restricted to authenticated users who are members of the room. No table is directly readable or writable from the client; room changes go through the supplied RPC functions.
