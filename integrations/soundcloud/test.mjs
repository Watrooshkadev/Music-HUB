// Local integration test. Only the loopback client uses a real network socket.
import assert from 'node:assert/strict'
import {createHash} from 'node:crypto'
Object.assign(process.env,{PORT:'18921', SC_CLIENT_ID:'test', SC_CLIENT_SECRET:'fixture',
  SC_REDIRECT_URI:'https://example.org/callback'})
const client=globalThis.fetch
const base='http://127.0.0.1:18921'
let challenge
globalThis.fetch=async (url,options)=>{
  const path=new URL(url).pathname
  if(path==='/oauth/token'){
    assert.equal(createHash('sha256').update(options.body.get('code_verifier')).digest('base64url'),challenge)
    return Response.json({access_token:'test'})
  }
  assert.equal(options.headers.Authorization,'OAuth test')
  if(path==='/me/tracks'||path==='/me/likes/tracks')return Response.json({collection:[
    {id:1,access:'playable',license:'no-rights-reserved'},
    {id:2,access:'preview'}, {id:3,access:'playable',license:'all-rights-reserved'}]})
  if(path.includes('tracks%3A1/'))return Response.json({hls_aac_160_url:'https://example.org/test.m3u8'})
  return Response.json({preview_mp3_128_url:'https://example.org/preview'})
}
await import('./server.mjs')
const login=await client(base+'/login',{redirect:'manual'})
const params=new URL(login.headers.get('location')).searchParams
challenge=params.get('code_challenge')
const callback=base+'/callback?code=test&state='+params.get('state')
assert.equal((await client(callback)).status,401)
const pin=(await (await client(callback,{headers:{cookie:login.headers.get('set-cookie').split(';')[0]}})).text()).trim().slice(-16)
const call=(path,key,method='GET')=>client(base+path,{method,headers:{Authorization:'Bearer '+key}})
const {session}=await (await call('/pair',pin,'POST')).json()
assert.ok(session)
assert.equal((await call('/pair',pin,'POST')).status,401)
const stream=id=>call('/stream?urn=soundcloud:tracks:'+id,session)
assert.equal((await stream(1)).status,401)
assert.equal((await (await call('/likes',session)).json()).tracks.length,1)
assert.equal((await stream(3)).status,401)
assert.equal((await (await call('/uploads',session)).json()).tracks.length,2)
assert.equal((await stream(2)).status,401)
assert.equal((await stream(3)).status,404)
assert.equal((await (await stream(1)).json()).url,'https://example.org/test.m3u8')
await call('/logout',session,'POST')
assert.equal((await stream(1)).status,401)
console.log('Passed: state, PKCE, pairing, library permissions, HLS, preview rejection and logout')
process.exit(0)
