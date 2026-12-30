// Playwright captures the live UI. Seed only an empty, disposable instance on loopback.
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { writeFileSync } from 'node:fs';
import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { chromium } from 'playwright';

const baseURL = 'http://127.0.0.1:18192';
const browser = await chromium.launch({ executablePath: process.env.BANK_CHROME });
const seed = await browser.newContext({baseURL});
const api = seed.request;
const guest = await (await api.get('/session')).json();
await api.post('/login', {form: {username:'operator', password:process.env.BANK_OPERATOR_PASSWORD, _csrf:guest.csrf}});
const staff = await (await api.get('/session')).json();
assert.equal(staff.user, 'operator');
async function get(path) {
  const r = await api.get(path);
  assert.equal(r.status(), 200);
  return r.json();
}
async function create(path, data) {
  const r = await api.post(path,{data,headers:{'X-CSRF-TOKEN':staff.csrf, 'Idempotency-Key':randomUUID()}});
  assert.equal(r.status(),200);
  return r.json();
}
assert.deepEqual(await get('/customers'), []);
async function open(name, number) {
  const customer = await create('/customers', {name,email:number+'@example.com',phone:'0000000000'});
  return create('/account',{customerId:customer.id,accountNumber:number,accountType:'Savings'});
}
const a = await open('Asha Rao','DEMO-1000');
const b = await open('Dev Kumar','DEMO-1001');
const path = '/account/'+a.id;
await create(path+'/deposit',{amount:1000});
const size = {width:1440,height:710};
const ctx = await browser.newContext({baseURL,storageState:await seed.storageState(), viewport:size,
  locale:'en-IN',timezoneId:'Asia/Kolkata'});
const page = await ctx.newPage();
const start = Date.now();
// Timestamp real page captures on a 10 fps timeline. Hold the last frame if
// rendering a frame takes longer than 100 ms on the CI worker.
const encoder = spawn('ffmpeg',['-loglevel','error','-f','image2pipe','-framerate','10','-i','pipe:0',
    '-an','-c:v','libx264','-preset','ultrafast','-crf','12','-pix_fmt','yuv420p','capture.mp4'],
    {stdio:['pipe','ignore','inherit']});
const finish = once(encoder,'close');
async function record() {
  let k=0;
  while (k<1200) {
    const frame=await page.screenshot({type:'jpeg',quality:96,timeout:5000});
    const elapsed=Math.floor((Date.now()-start)/100);
    do {
      if(!encoder.stdin.write(frame))await once(encoder.stdin,'drain');
      k++;
    } while(k<=elapsed&&k<1200);
    await page.waitForTimeout(Math.max(0,k*100+start-Date.now()));
  }
  encoder.stdin.end();
  const [code]=await finish;
  assert.equal(code,0);
}
const at = sec => page.waitForTimeout(Math.max(0,start + sec*1000 - Date.now()));
const action = name => '[data-do="'+name+'"]';
async function click(selector) {
  const element = page.locator(selector).first();
  await element.hover();
  await page.waitForTimeout(420);
  await element.click();
}
const submit = '#buttons button[type=submit]';
const close = '#buttons [data-do=cancel]';
await page.goto('/');
const video=record();
await page.waitForSelector('#sync.good');
await at(5); await click(action('Accounts'));
await at(12); await click(action('Overview'));
await at(15); await click(action('transfer'));
await page.locator('[name=source]').selectOption(String(a.id));
await page.locator('[name=toAccountId]').selectOption(String(b.id));
await at(19); await page.locator('[name=amount]').pressSequentially('250',{delay:240});
await at(23); await click(submit);
await at(29);
const sent = page.waitForResponse(r=>r.url().endsWith('/transfer') && r.request().method()==='POST');
await click(submit);
const res = await sent;
assert.equal(res.status(),200);
const [out,inc] = await res.json();
assert.equal(out.reference,inc.reference);
assert.equal(out.balanceAfter,750);
assert.equal(inc.balanceAfter,250);
await page.getByText('Transaction receipt',{exact:true}).waitFor();
console.log('Transfer',res.status(),out.reference,out.balanceAfter,inc.balanceAfter);
await at(38); await click(close); await click('nav '+action('Statements'));
await page.getByText('Transfer in',{exact:true}).first().waitFor({state:'attached'});
await at(46); await click(action('Accounts'));
const before = await get('/transactions');
assert.equal(before.length,3);
const balances = async()=>Promise.all([a,b].map(async x=>(await get('/account/'+x.id)).balance));
assert.deepEqual(await balances(),[750,250]);
await at(53); await click(action('Overview'));
await at(55); await click(action('withdraw'));
await page.locator('[name=source]').selectOption(String(a.id));
await at(58); await page.locator('[name=amount]').pressSequentially('900',{delay:290});
await at(62); await click(submit);
await page.locator('#error').filter({hasText:'Insufficient funds'}).waitFor();
await at(69); await click(close);
await at(71);
// A separate request goes directly to Spring, even though the form already refused it.
// The recording overlay shows the actual request, status, error and follow-up reads.
await page.evaluate(({path})=>{
  const dialog=document.createElement('dialog');
  dialog.id='evidence';
  dialog.style.cssText='width:810px;max-width:90vw;padding:34px 44px;background:#0c2032;color:white;border-radius:18px';
  const tag = document.createElement('div');
  tag.style.cssText='color:#77e5bd;font:700 15px Arial;letter-spacing:2px';
  tag.textContent='LIVE API CHECK     /     SPRING BOOT';
  const pre=document.createElement('pre');
  pre.style.cssText='font:22px/1.6 monospace;color:#eff5fb;margin-bottom:0;white-space:pre-wrap';
  pre.textContent='POST  '+path+'/withdraw\n'+JSON.stringify({amount:900},null,2);
  dialog.append(tag,pre);
  document.body.append(dialog);dialog.showModal();
}, {path});
await at(76);
const error = await page.evaluate(async ({path})=>{
  const info = await (await fetch('/session')).json();
  const r=await fetch(path+'/withdraw',{method:'POST',headers:{'Content-Type':'application/json',
    'X-CSRF-TOKEN':info.csrf,'Idempotency-Key':crypto.randomUUID()},body:JSON.stringify({amount:900})});
  const body=await r.json();
  document.querySelector('#evidence pre').textContent+='\n\nHTTP '+r.status+'   '+body.message;
  return {status:r.status,message:body.message};
},{path});
assert.equal(error.status,400);assert.match(error.message,/Insufficient funds/);
console.log('Rejected',error);
await at(82);
const after = await get('/transactions');
assert.deepEqual(after,before);
const now = await balances();
assert.deepEqual(now,[750,250]);
console.log('Balances after rejection',now,'unchanged rows',after.length);
await page.evaluate(({now,rows})=>{
  document.querySelector('#evidence pre').textContent+='\n\nGET  /account            INR '+now.join('   |   INR ')+'\nGET  /transactions       '+rows+' entries, unchanged';
},{now,rows:after.length});
await at(90);await page.evaluate(()=>document.querySelector('#evidence').remove());
await click(action('Accounts'));
await at(95);await click('nav '+action('Statements'));
await at(101);
const check = page.waitForResponse(r=>r.url().endsWith('/reconciliation'));
await click(action('check'));
const report=await (await check).json();
assert.deepEqual([report.entries,report.balanceErrors,report.pairErrors],[3,0,0]);
console.log('Reconciliation',report);
await at(112);await click(close);await click(action('Accounts'));
await at(121);
await video;
await ctx.close();
await browser.close();

const cues = [
  [0, 'BANK MANAGEMENT SYSTEM', 'Vivek S Danaraddi    /    Java 17, Spring Boot and MySQL    /    Fictional accounts'],
  [5, '01    STARTING BALANCES', 'Asha has INR 1,000. Dev has INR 0. We will move INR 250 between them.'],
  [12, '02    TRANSFER', 'Choose Transfer and check the sender and recipient.'],
  [19, '02    TRANSFER', 'Enter INR 250. The review screen should show INR 750 left for Asha.'],
  [29, '03    RECEIPT', 'Spring accepted the transfer. The receipt shows the debit and the new balance.'],
  [38, '03    STATEMENT', 'The debit and credit share one reference. The original deposit is still visible.'],
  [46, '04    BALANCE CHECK', 'Asha has INR 750 and Dev has INR 250. The total is still INR 1,000.'],
  [53, '05    INSUFFICIENT FUNDS', 'Try to withdraw INR 900 from Asha. That is INR 150 more than she has.'],
  [62, '05    FORM VALIDATION', 'The form catches the overdraft before it sends a request.'],
  [71, '06    SERVER VALIDATION', 'Now send the same withdrawal directly to the API with a fresh request ID.'],
  [76, '06    SERVER VALIDATION', 'The server also rejects it. HTTP 400 reports insufficient funds.'],
  [82, '07    READ BACK FROM MYSQL', 'Fresh API reads confirm both balances and all three ledger entries are unchanged.'],
  [90, '07    READ BACK FROM MYSQL', 'The accounts still show INR 750 and INR 250.'],
  [95, '07    READ BACK FROM MYSQL', 'There is no withdrawal on the statement.'],
  [101, '08    RECONCILIATION', 'The ledger matches both balances and the two sides of the transfer agree.'],
  [112, 'BANK MANAGEMENT SYSTEM', 'One transfer posted. One withdrawal refused. All INR 1,000 accounted for.']
];
const stamp = n => '0:'+String(Math.floor(n/60)).padStart(2,'0')+':'+String(n%60).padStart(2,'0')+'.00';
let ass = '[Script Info]\nScriptType: v4.00+\nPlayResX: 1440\nPlayResY: 810\n\n[V4+ Styles]\n'+
'Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\n'+
'Style: Tag,Liberation Sans,19,&H00BDE577,&H0,&H0,&H0,-1,0,0,0,100,100,1,0,1,0,0,7,42,30,727,1\n'+
'Style: Body,Liberation Sans,29,&H00FFFFFF,&H0,&H0,&H0,0,0,0,0,100,100,0,0,1,0,0,7,42,30,756,1\n\n'+
'[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n';
cues.forEach(([start,tag,line],i)=>{
  for (const [style,value] of [['Tag',tag],['Body',line]])
    ass+='Dialogue: 0,'+stamp(start)+','+stamp(cues[i+1]?.[0]??120)+','+style+',,0,0,0,,'+value+'\n';
});
writeFileSync('captions.ass',ass);
