// Reference adapter for the Supabase Auth SDK. Pin the client to its environment.
// The SDK owns session persistence and refresh. Resolve the role via GET /me.
export function authContract(client, environment = 'test') {
  const urls = {test:'https://cgsjvybwtfngxdjgzaij.supabase.co',dev:'https://oxyatnulauoqmrflinjk.supabase.co'}
  if (!Object.hasOwn(urls,environment) || client.supabaseUrl?.replace(/\/$/, '') !== urls[environment]) {
    throw new Error('Unexpected project')
  }
  const auth = client.auth
  function credentials(input, registration = false) {
    const keys = registration ? ['email','password','display_name'] : ['email','password']
    if (!input || Object.keys(input).some(key => !keys.includes(key)) ||
        !keys.every(key => typeof input[key] === 'string' && input[key].trim())) {
      throw new TypeError('Invalid fields')
    }
    return { email: input.email.trim(), password: input.password }
  }
  return {
    registerStudent(input) {
      const account = credentials(input, true)
      const name = input.display_name.trim()
      if ([...name].length > 80) throw new TypeError('Invalid display name')
      return auth.signUp({ ...account, options: { data: { calma_student: true, display_name: name } } })
    },
    login(input) { return auth.signInWithPassword(credentials(input)) },
    refresh() { return auth.refreshSession() },
    logout() { return auth.signOut({ scope: 'local' }) },
  }
}
