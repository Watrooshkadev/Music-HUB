import {createServer} from 'node:http'
import {randomBytes, createHash} from 'node:crypto'

const {SC_CLIENT_ID: id, SC_CLIENT_SECRET: secret, SC_REDIRECT_URI: redirect} = process.env
if (!id || !secret || !redirect?.startsWith('https://') || new URL(redirect).pathname !== '/callback')
  throw Error('Configure SC_CLIENT_ID, SC_CLIENT_SECRET and HTTPS SC_REDIRECT_URI ending in /callback')
const pending = new Map(), codes = new Map(), sessions = new Map()
const random = () => randomBytes(32).toString('base64url')
function put(map, key, value, seconds) {
  map.set(key, value)
  setTimeout(() => map.delete(key), seconds * 1000).unref()
  return key
}
async function json(url, options) {
  const res = await fetch(url, {...options, redirect:'error', signal:AbortSignal.timeout(15000)})
  if (!res.ok) throw Error('upstream')
  return res.json()
}
const api = 'https://api.soundcloud.com'
async function library(session, path, own) {
  let url = new URL(api + path + '?limit=100&linked_partitioning=true')
  const rows = []
  for (let page=0; page<10 && url; page++) {
    if (url.origin !== api || url.pathname !== path) throw Error('pagination')
    const data = await json(url, {headers:{Authorization:'OAuth '+session.token}})
    for (const t of data.collection ?? data) {
      const urn = t.urn || 'soundcloud:tracks:'+t.id
      if (!/^soundcloud:tracks:\d+$/.test(urn) || t.access !== 'playable' ||
          t.streamable === false || (!own && t.license !== 'no-rights-reserved')) continue
      session.allowed.add(urn)
      rows.push({urn,title:t.title, artist:t.user?.username, artwork:t.artwork_url,
        link:t.permalink_url, duration:t.duration})
    }
    url = data.next_href ? new URL(data.next_href) : null
  }
  return rows
}
createServer(async (req,res) => {
  res.setHeader('Cache-Control','no-store')
  res.setHeader('Referrer-Policy','no-referrer')
  res.setHeader('Content-Type','application/json; charset=utf-8')
  const send = (value,status=200) => { res.statusCode=status; res.end(JSON.stringify(value)) }
  const failure = () => send({error:'unauthorized'},401)
  try {
    const {pathname,searchParams:q} = new URL(req.url,'http://localhost')
    if (pathname === '/login' && req.method === 'GET') {
      const state=random(), verifier=random()
      put(pending,state,verifier,600)
      res.setHeader('Set-Cookie','sc_state='+state+'; HttpOnly; Secure; SameSite=Lax; Path=/callback; Max-Age=600')
      const params = new URLSearchParams({client_id:id,redirect_uri:redirect,response_type:'code',
        state,code_challenge_method:'S256',code_challenge:createHash('sha256').update(verifier).digest('base64url')})
      res.writeHead(302,{Location:'https://secure.soundcloud.com/authorize?'+params})
      return res.end()
    }
    if (pathname === '/callback' && req.method === 'GET') {
      const state=q.get('state'), verifier=pending.get(state)
      if (!verifier || !q.get('code') || !req.headers.cookie?.split('; ').includes('sc_state='+state)) return failure()
      pending.delete(state)
      const token=await json('https://secure.soundcloud.com/oauth/token',{method:'POST',
        body:new URLSearchParams({client_id:id,client_secret:secret,grant_type:'authorization_code',
          code:q.get('code'),redirect_uri:redirect,code_verifier:verifier})})
      if (!token.access_token) return failure()
      const pin=put(codes,randomBytes(8).toString('hex'),{token:token.access_token,allowed:new Set(),
        until:Date.now()+1000*(token.expires_in || 3600)},120)
      res.setHeader('Content-Type','text/plain; charset=utf-8')
      return res.end('Music HUB — скопируйте код в приложение в течение 2 минут. Никому его не сообщайте.\n\n'+pin)
    }
    const key=req.headers.authorization?.match(/^Bearer ([\w-]+)$/)?.[1]
    if (pathname === '/pair' && req.method === 'POST') {
      const value=codes.get(key)
      if (!value) return failure()
      codes.delete(key)
      return send({session:put(sessions,random(),value,Math.max(1,(value.until-Date.now())/1000))})
    }
    const session=sessions.get(key)
    if (!session || Date.now() >= session.until) return failure()
    if (pathname === '/logout' && req.method === 'POST') {
      sessions.delete(key)
      return send({})
    }
    if (pathname === '/uploads' || pathname === '/likes') {
      const own=pathname === '/uploads'
      return send({tracks:await library(session,own?'/me/tracks':'/me/likes/tracks',own)})
    }
    const urn=q.get('urn')
    if (pathname === '/stream' && session.allowed.has(urn)) {
      const data=await json(api+'/tracks/'+encodeURIComponent(urn)+'/streams',
        {headers:{Authorization:'OAuth '+session.token}})
      const url=data.hls_aac_160_url || data.hls_mp3_128_url
      if (url?.startsWith('https://')) return send({url})
      return send({error:'no_full_stream'},404)
    }
    return failure()
  } catch { send({error:'request_failed'},502) }
}).listen(Number(process.env.PORT || 8787),'127.0.0.1')
