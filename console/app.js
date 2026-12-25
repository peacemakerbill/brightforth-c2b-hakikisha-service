/* Generated from the controllers of this service: every endpoint, with its access rule and a sample request. */
const ENDPOINTS = [{"m":"GET","p":"/api/v1/admin/accounts","g":"Admin accounts","d":"","a":"ADMIN","b":null,"q":[["q",false,""]],"f":[]},{"m":"POST","p":"/api/v1/admin/lookup","g":"Admin lookup","d":"","a":"ADMIN","b":{"enabled":true},"q":[],"f":[]},{"m":"GET","p":"/api/v1/admin/lookups","g":"Admin lookups","d":"","a":"ADMIN","b":null,"q":[["limit",true,"50"]],"f":[]},{"m":"GET","p":"/api/v1/admin/status","g":"Admin status","d":"","a":"ADMIN","b":null,"q":[],"f":[]},{"m":"POST","p":"/api/v1/admin/sync","g":"Admin sync","d":"","a":"ADMIN","b":null,"q":[],"f":[]},{"m":"POST","p":"/api/v1/c2b/hakikisha/name-lookup","g":"Hakikisha","d":"","a":"Safaricom (Basic or bearer token)","b":null,"q":[],"f":[]},{"m":"GET","p":"/health","g":"Health","d":"","a":"public","b":null,"q":[],"f":[]},{"m":"POST","p":"/oauth2/v1/generate","g":"Oauth2","d":"","a":"Safaricom (Basic or bearer token)","b":null,"q":[["grant_type",true,""]],"f":[]},{"m":"GET","p":"/api/v1/privacy/export","g":"Privacy","d":"","a":"signed in","b":null,"q":[],"f":[]}];
const lookupState = {session: null};
boot('hakikisha', [
  {title: 'Status', admin: true, roles: ['FINANCE'], sub: 'Is the lookup answering, and is its copy of the accounts fresh.', render: async () => {
    const s = await api('hakikisha', 'GET', '/api/v1/admin/status');
    const when = s.lastSync.at ? new Date(s.lastSync.at).toLocaleString() : 'never';
    return [
      h('div', {class: 'card'}, h('h3', {}, 'Lookup'),
        h('p', {}, 'Answering Safaricom: ', h('b', {}, s.enabled ? 'yes' : 'no, switched off'), '. Paybill ', h('b', {}, s.shortcode), '.'),
        h('p', {class: 'muted'}, `${s.accountsStored} accounts stored. Last sync ${when}: ${s.lastSync.ok ? 'ok' : (s.lastSync.error || 'failed')}.`),
        h('div', {class: 'row'}, btn('Sync now', async () => { const r = await api('hakikisha', 'POST', '/api/v1/admin/sync', {}); toast(r.saved + ' accounts saved'); refresh(); }),
          store.user.role === 'ADMIN' ? btn(s.enabled ? 'Switch off' : 'Switch on', async () => { await api('hakikisha', 'POST', '/api/v1/admin/lookup', {enabled: !s.enabled}); refresh(); }, s.enabled ? 'red' : '') : null)),
      h('div', {class: 'card'}, h('h3', {}, 'Last 24 hours'),
        ...Object.entries(s.lookupsLast24h).map(([k, v]) => h('div', {}, h('span', {class: 'pill'}, k), ' ', h('b', {}, String(v)))))];
  }},
  {title: 'Try a lookup', admin: true, roles: ['FINANCE'], sub: 'Asks the lookup the way Safaricom does. You never see the credentials.', render: () =>
    form('Name lookup', [{name: 'account', label: 'Account number (the customer\'s phone)', hint: '254712345678'}], 'Look up', async v => {
      if (!lookupState.session) lookupState.session = await api('hakikisha', 'GET', '/console/v1/session');
      const s = lookupState.session;
      try {
        const r = await api('hakikisha', 'POST', '/api/v1/c2b/hakikisha/name-lookup',
          {requestId: uid(), timestamp: String(Math.floor(Date.now() / 1000)), accountNumber: v.account, shortcode: s.shortcode},
          {Authorization: 'Bearer ' + s.accessToken});
        toast('Name: ' + r.accountName);
      } catch (e) { if (e.status === 401) lookupState.session = null; throw new Error(e.body?.errorMessage || e.message); }
    })},
  {title: 'Accounts', admin: true, roles: ['FINANCE'], sub: 'Search the copy of wallet accounts by phone number or name.', render: () => {
    const box = h('div', {});
    return [form('Search', [{name: 'q', label: 'Phone number, name or user id'}], 'Search', async v => {
      const rows = await api('hakikisha', 'GET', '/api/v1/admin/accounts?q=' + encodeURIComponent(v.q));
      box.replaceChildren(...(rows.length ? rows.map(a => h('div', {class: 'card'}, h('h3', {}, a.fullName || '(no name)'),
        h('div', {class: 'muted'}, `${a.accountNumber}  ${a.frozen ? 'frozen' : 'active'}${a.ambiguous ? '  shared by two wallets' : ''}`))) : [empty('No account matches.')]));
    }), box];
  }},
  {title: 'Recent lookups', admin: true, roles: ['FINANCE'], sub: 'What was asked and how it was answered. Numbers are masked and names are not kept.', render: async () => {
    const rows = await api('hakikisha', 'GET', '/api/v1/admin/lookups?limit=50');
    return rows.length ? rows.map(r => h('div', {class: 'card'}, h('span', {class: 'pill'}, r.outcome), ' ', h('b', {}, r.account),
      h('div', {class: 'muted'}, new Date(r.at).toLocaleString()))) : [empty('Nothing yet.')];
  }},
  explorerTab('hakikisha', ENDPOINTS),
]);
