// Shared by the Deno entry point and Node's integration runner. No secret key.
export const projects = Object.freeze({
  test: "https://cgsjvybwtfngxdjgzaij.supabase.co",
  dev: "https://oxyatnulauoqmrflinjk.supabase.co",
});
export const origin = projects.test;
const uuid = /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i;
const errors = {
  401: "unauthorized", 403: "forbidden", 404: "not_found",
  409: "conflict", 422: "validation", 429: "rate_limited", 503: "unavailable",
};

function route(method, path) {
  const relative = path.replace(/^\/(?:functions\/v1\/)?calma(?=\/)/, "");
  if (method === "GET" && relative === "/v1/me") return { op: "me" };
  if (method === "GET" && relative === "/v1/cases") return { op: "cases" };
  if (method !== "POST") return null;
  if (relative === "/v1/consents") return { op: "grant" };
  const id = relative.match(/^\/v1\/consents\/([^/]+)\/revoke$/)?.[1];
  return id && uuid.test(id) ? { op: "revoke", id } : null;
}

// This check only rejects misrouted tokens. It never authenticates a caller.
// Auth /user and the PostgREST RPC must both verify the same bearer.
function routedSubject(token, project) {
  try {
    const part = token.split(".")[1].replaceAll("-", "+").replaceAll("_", "/");
    const claims = JSON.parse(atob(part.padEnd(Math.ceil(part.length / 4) * 4, "=")));
    return uuid.test(claims.sub) && claims.role === "authenticated" &&
      claims.iss === project + "/auth/v1" && claims.aud === "authenticated" &&
      Number.isSafeInteger(claims.exp) && claims.exp > Date.now() / 1000 && claims.sub;
  } catch { return false; }
}

export function makeHandler(project, publishable, transport = fetch, environment = "test") {
  if (!Object.hasOwn(projects, environment) || project !== projects[environment] || !publishable?.startsWith("sb_publishable_")) {
    throw new Error("Invalid project or publishable configuration");
  }
  return async request => {
    let requestId = crypto.randomUUID();
    function reply(status, data) {
      const code = errors[status] ?? "unavailable";
      return Response.json(status === 200 ? data :
        { code, message: "Permintaan tidak dapat diproses.", request_id: requestId },
        { status, headers: { "cache-control": "no-store", "x-request-id": requestId } });
    }
    try {
      const url = new URL(request.url);
      const action = route(request.method, url.pathname);
      if (!action || url.search) return reply(404);
      const auth = request.headers.get("authorization") || "";
      if (!/^Bearer [\w-]+\.[\w-]+\.[\w-]+$/.test(auth) || auth.length > 8192) return reply(401);
      const subject = routedSubject(auth.slice(7), project);
      if (!subject) return reply(401);
      const call = (path, body) => transport(project + path, {
        method: body ? "POST" : "GET", redirect: "error", signal: AbortSignal.timeout(8000),
        headers: { apikey: publishable, Authorization: auth, "content-type": "application/json" },
        body: body && JSON.stringify(body),
      });
      const who = await call("/auth/v1/user");
      if (!who.ok) return reply(who.status === 429 ? 429 : who.status >= 500 ? 503 : 401);
      const user = await who.json();
      if (user.id !== subject || user.is_anonymous || !user.email_confirmed_at) return reply(401);
      let payload = action.id ? { id: action.id } : {};
      if (action.op === "grant") {
        if (request.headers.get("content-type")?.split(";")[0] !== "application/json") return reply(422);
        const reader = request.body?.getReader();
        if (!reader) return reply(422);
        const bytes = new Uint8Array(4096);
        let size = 0;
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          if (size + value.length > bytes.length) { await reader.cancel(); return reply(422); }
          bytes.set(value, size);
          size += value.length;
        }
        try { payload = JSON.parse(new TextDecoder("utf-8", {fatal:true}).decode(bytes.subarray(0,size))); }
        catch { return reply(422); }
        if (!payload || Array.isArray(payload) || typeof payload !== "object") return reply(422);
      } else if (request.body && (await request.body.getReader().read()).value?.length) {
        return reply(422);
      }
      const rpc = await call("/rest/v1/rpc/calma_access", { op: action.op, payload });
      if (!rpc.ok) return reply([401,403,429].includes(rpc.status) ? rpc.status : 503);
      const result = await rpc.json();
      if (!uuid.test(result.request_id)) return reply(503);
      requestId = result.request_id;
      return reply([200,401,403,404,409,422,503].includes(result.status) ? result.status : 503, result.data);
    } catch { return reply(503); }
  };
}
