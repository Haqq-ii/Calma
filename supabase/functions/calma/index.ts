import { makeHandler } from "./handler.mjs";

Deno.serve(makeHandler(
  Deno.env.get("SUPABASE_URL"),
  Deno.env.get("CALMA_PUBLISHABLE_KEY"),
));
