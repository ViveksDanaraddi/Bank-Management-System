const $=s=>document.querySelector(s), modal=$('dialog'), form=$('form');
const esc=x=>String(x??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;');
const money=x=>Number(x).toLocaleString('en-IN',{style:'currency',currency:'INR'});
let customers=[],accounts=[],entries=[],tab='Overview',action,id;
const owner=a=>customers.find(c=>c.id===a.customerId)?.name||'';
const account=n=>accounts.find(a=>a.id===Number(n));

const options=(rows,caption)=>rows.map(r=>'<option value="'+r.id+'">'+esc(caption(r))+'</option>').join('');
const caption=a=>a.accountNumber+' · '+owner(a)+' · '+money(a.balance);
let session;
async function request(path,method='GET',data,key){
  const headers={'Content-Type':'application/json','X-CSRF-TOKEN':session.csrf};
  if(key)headers['Idempotency-Key']=key;
  const r=await fetch(path,{method,headers,body:JSON.stringify(data)});
  if(r.status===401||r.status===403){location.replace('/signin.html?expired');throw Error('Session ended.')}
  const value=r.headers.get('content-type')?.includes('json')?await r.json():await r.text();
  if(!r.ok)throw Error(value.errors?Object.entries(value.errors).map(([k,v])=>k+' '+v).join(', '):value.message||'Request failed ('+r.status+')');
  return value;
}

const paths={
  Overview:'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  Accounts:'M2 5h20v14H2z M2 10h20 M6 15h3',
  Customers:'M15 21v-2a6 6 0 0 0-12 0v2 M13 7a4 4 0 1 1-8 0a4 4 0 1 1 8 0 M17 4a4 4 0 0 1 0 7 M18 15q4 1 4 6',
  Statements:'M5 3h14v18H5z M9 8h6 M9 12h6 M9 16h4',
  deposit:'M12 3v12 M7 10l5 5 5-5 M4 15v5h16v-5',
  withdraw:'M12 16V3 M7 8l5-5 5 5 M4 15v5h16v-5',
  transfer:'M3 7h17l-4-4 M21 17H4l4 4',
  eye:'M2 12Q12 -3 22 12Q12 27 2 12 M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0'
};
const icon=k=>`<svg aria-hidden="true" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[k]}"/></svg>`;
const btn=(a,s,n='',cls='link')=>`<button type="button" data-do="${a}" data-id="${n}" class="${cls}">${s}</button>`;
const tags={DEPOSIT:'Deposit',WITHDRAW:'Withdrawal',TRANSFER_IN:'Transfer in',TRANSFER_OUT:'Transfer out'};
const when=t=>new Date(t.createdAt).toLocaleString('en-IN',{day:'2-digit',month:'short',year:'numeric',hour:'2-digit',minute:'2-digit'});
const ymd=t=>{let d=new Date(t.createdAt);return [d.getFullYear(),('0'+(d.getMonth()+1)).slice(-2),('0'+d.getDate()).slice(-2)].join('-')};
const debit=t=>['WITHDRAW','TRANSFER_OUT'].includes(t.transactionType);
const nameplate=(name,other)=>`<div class="person"><span class="avatar">${esc(name.trim().split(/\s+/).slice(0,2).map(s=>s[0]).join('').toUpperCase())}</span><div><strong>${esc(name)}</strong><small>${esc(other)}</small></div></div>`;
let page=0,hidden=false,records=[],pending=null,posting=false,last='',serial=0;
const nav=['Overview','Accounts','Customers','Statements'];
$('#date').textContent=new Date().toLocaleDateString('en-IN',{weekday:'long',day:'numeric',month:'long',year:'numeric'});
const art=`<svg class="art" viewBox="0 0 400 300" preserveAspectRatio="none" fill="none" stroke="#7ff5c2" opacity=".3">${Array.from({length:42},(_,i)=>`<path d="M${i*2} 310 C ${305-i*2} ${305-i*4}, ${90+i*7} ${70+i*5},410 ${5+i*3}"/>`).join('')}</svg>`;

const panel=$('#trends');
let days=7;
const snapshot=()=>({tab,page,values:['#search','#filter','#type','#from','#to'].map(s=>$(s).value)});
const trail=[];
function goBack(){
 const prev=trail.pop();if(!prev)return;
 view(prev.tab,0,false);
 ['#search','#filter','#type','#from','#to'].forEach((s,i)=>$(s).value=prev.values[i]);
 page=prev.page; render();
}
function flow(){
 panel.hidden=tab!=='Overview'||hidden||!entries.length;
 if(panel.hidden)return;
 const periods=Array.from({length:days},(_,i)=>{
   const d=new Date();d.setDate(d.getDate()-days+1+i);
   return {key:ymd({createdAt:d}),day:d.toLocaleDateString('en-IN',{day:'numeric',month:'short'}),sum:[0,0]};
 });
 const byDate=new Map(periods.map(d=>[d.key,d]));
 for(const t of entries){
   const row=byDate.get(ymd(t)); if(!row)continue;
   if(t.transactionType==='DEPOSIT')row.sum[0]+=Math.round(t.amount*100);
   if(t.transactionType==='WITHDRAW')row.sum[1]+=Math.round(t.amount*100);
 }
 const high=Math.max(1,...periods.flatMap(d=>d.sum));
 const sums=[0,1].map(i=>periods.reduce((s,d)=>s+d.sum[i],0)/100);
 const legend=['Deposited','Withdrawn'].map((label,i)=>`<div><small><i class="key k${i}"></i>${label}</small><strong>${money(sums[i])}</strong></div>`).join('');
 const bars=periods.map((d,i)=>{
   const label=d.day+' · Deposits '+money(d.sum[0]/100)+' · Withdrawals '+money(d.sum[1]/100);
   return `<button class="bars" data-do="day" data-id="${d.key}" aria-label="${label}" title="${label}">${d.sum.map((v,j)=>`<i class="k${j}" style="height:${v?Math.max(3,100*v/high):0}%"></i>`).join('')}<small>${days===7||[0,7,14,21,29].includes(i)?d.day:''}</small></button>`;
 }).join('');
 panel.innerHTML=`<div class="row"><h2>Cash flow</h2><div class="switch">${btn('span','7 days',7,days===7?'selected':'')}${btn('span','30 days',30,days===30?'selected':'')}</div></div><div class="flow"><div class="legend">${legend}</div><div class="chart">${bars}</div></div><small>Internal transfers excluded. Select a day to see its statement.</small>`;
}
function theme(dark){
 document.body.classList.toggle('dark',dark);
 $('#theme').textContent=dark?'☀  Light mode':'☾  Dark mode';
 try{localStorage.setItem('bank:theme',dark?'dark':'light')}catch{}
}
try{theme(localStorage.getItem('bank:theme')==='dark')}catch{theme(false)}
function overview(){
 flow();
 $('#return').hidden=!trail.length;
 $('#nav').innerHTML=nav.map(k=>btn(k,icon(k)+k,'',tab===k?'active':'')).join('');
 $('h1').textContent=tab;
 const a=$('#new'), isAccount=tab==='Accounts'&&customers.length;
 a.dataset.do=isAccount?'account':'customer';a.textContent=isAccount?'+ Open account':'+ New customer';
 const total=accounts.reduce((n,a)=>n+Math.round(a.balance*100),0)/100;
 const quick=['deposit','withdraw','transfer'].map(k=>btn(k,`<span class="round">${icon(k)}</span>${k[0].toUpperCase()+k.slice(1)}`,'','')).join('');
 $('#summary').innerHTML=tab==='Overview'?`<div class="grid"><section class="balance">${art}<small>Combined balance <button data-do="hide" aria-label="Toggle balance visibility">${icon('eye')}</button></small><h2>${hidden?'₹ ••••••':money(total)}</h2><div class="metrics"><div><small>Accounts</small><strong>${accounts.length}</strong></div><div><small>Customers</small><strong>${customers.length}</strong></div></div></section><section class="quick panel"><div class="row"><h2>Quick actions</h2>${btn('account','Open account +')}</div><div class="actions">${quick}</div></section></div>`:'';
 const f=$('#filter'), old=f.value;
 f.innerHTML='<option value="">All accounts</option>'+options(accounts,caption);
 if(account(old))f.value=old;
 $('#filters').hidden=tab!=='Statements';
 $('#label').textContent=({Overview:'Recent transactions',Accounts:'Account directory',Customers:'Customer directory',Statements:'Transaction history'})[tab];
 $('#search').placeholder=tab==='Customers'?'Name, email or phone':tab==='Accounts'?'Name or account number':'Search transactions';
 render();
}
function render(){
 const q=$('#search').value.trim().toLowerCase(),match=(...v)=>v.join(' ').toLowerCase().includes(q);
 let heads,rows;
 if(tab==='Customers'){
   heads=['Customer','Phone','Accounts','Manage'];
   records=customers.filter(c=>match(c.name,c.email,c.phone)).map(c=>[c.name,c.email,c.phone,accounts.filter(a=>a.customerId===c.id).length]);
   rows=customers.filter(c=>match(c.name,c.email,c.phone)).map(c=>[nameplate(c.name,c.email),esc(c.phone),accounts.filter(a=>a.customerId===c.id).length,btn('account','Open account',c.id)+btn('customer','Edit',c.id)+btn('delete','Delete',c.id,'link danger')]);
 }else if(tab==='Accounts'){
   heads=['Account holder','Type','Balance','Manage'];
   const found=accounts.filter(a=>match(owner(a),a.accountNumber,a.accountType));
   records=found.map(a=>[owner(a),a.accountNumber,a.accountType,a.balance]);
   rows=found.map(a=>[nameplate(owner(a),a.accountNumber),esc(a.accountType),money(a.balance),btn('statement','Statement',a.id)+btn('edit','Edit',a.id)+btn('delete','Delete',a.id,'link danger')]);
 }else{
   const date1=$('#from').value,date2=$('#to').value,filter=$('#filter').value,type=$('#type').value;
   const found=entries.filter(t=>{
     const a=account(t.accountId);
     return (!filter||+filter===t.accountId)&&(!type||tags[t.transactionType]===type)&&(!date1||ymd(t)>=date1)&&(!date2||ymd(t)<=date2)&&match(t.reference,t.amount,tags[t.transactionType],a?.accountNumber,a?owner(a):'',account(t.counterpartyId)?.accountNumber);
   });
   heads=['Transaction','Account','Date and time','Amount','Receipt'];
   records=found.map(t=>[t.createdAt,tags[t.transactionType],account(t.accountId)?.accountNumber,account(t.counterpartyId)?.accountNumber,(debit(t)?-1:1)*t.amount,t.balanceAfter,t.reference]);
   rows=found.map(t=>{
    const a=account(t.accountId);
    return [`<div class="person"><span class="avatar ${debit(t)?'out':''}">${icon(debit(t)?'withdraw':'deposit')}</span><div><strong>${tags[t.transactionType]}</strong><small>${esc(t.reference.slice(0,10))}</small></div></div>`,`${esc(a?owner(a):'')}<small>${esc(a?.accountNumber)}</small>`,esc(when(t)),`<strong class="${debit(t)?'':'in'}">${hidden?'••••':(debit(t)?'−':'+')+money(t.amount)}</strong>`,btn('receipt','View →',t.id)];
   });
 }
 $('#export').disabled=!records.length;
 const size=tab==='Overview'?6:12;
 page=Math.max(0,Math.min(page,Math.ceil(rows.length/size)-1));
 let start=page*size;
 const cells=rows.slice(start,start+size).map(row=>'<tr>'+row.map((s,i)=>`<td class="${i===row.length-2&&tab!=='Customers'?'num':''}">${s}</td>`).join('')+'</tr>').join('');
 let intro=customers.length===0?'customer':accounts.length===0?'account':entries.length===0&&tab!=='Accounts'&&tab!=='Customers'?'deposit':'';
 if(q||$('#filter').value||$('#type').value||$('#to').value||$('#from').value)intro='';
 const titles={customer:'Welcome to Bank',account:'Open your first account',deposit:'Make your first deposit'};
 const desc={customer:'Add a customer, then open an account to start recording transactions.',account:'Choose the customer and account type. The opening balance is zero.',deposit:'Deposits, withdrawals and transfers will appear here.'};
 $('#list').innerHTML=cells?`<div class="scroll"><table><thead><tr>${heads.map((s,i)=>`<th class="${i===heads.length-2&&tab!=='Customers'?'num':''}">${s}</th>`).join('')}</tr></thead><tbody>${cells}</tbody></table></div>`:`<div class="empty"><span class="round">${icon(intro==='customer'?'Customers':'Accounts')}</span><h2>${titles[intro]||'No matching records'}</h2><small>${desc[intro]||'Try another search or clear your filters.'}</small>${btn(intro||'clear',({customer:'+ Add customer',account:'+ Open account',deposit:'Deposit funds'})[intro]||'Clear filters','','primary')}</div>`;
 $('#paging').innerHTML=!rows.length?'':`<span>${start+1}–${Math.min(rows.length,start+size)} of ${rows.length}</span><div>${tab==='Overview'?btn('Statements','All statements →'):(page?btn('prev','← Previous'):'')+(start+size<rows.length?btn('next','Next →'):'')}</div>`;
}
async function refresh(force=false){
 const seq=++serial;
 try{
   const values=await Promise.all(['/customers','/account','/transactions'].map(p=>request(p)));
   if(seq!==serial)return;
   const stamp=JSON.stringify(values);
   if(force||stamp!==last){[customers,accounts,entries]=values;last=stamp;overview()}
   $('#sync').className='good';$('#sync').textContent='Updated '+new Date().toLocaleTimeString('en-IN');
   if($('#notice').dataset.offline){$('#notice').textContent='';delete $('#notice').dataset.offline}
 }catch(e){$('#sync').className='';$('#sync').textContent='Retry sync';$('#notice').dataset.offline=1;$('#notice').textContent='Connection lost. Displayed balances may be stale.'}
}
function view(k,n,remember=true){
 if(remember&&k!==tab){trail.push(snapshot());if(trail.length>20)trail.shift()}
 window.scrollTo(0,0);
 tab=k;page=0;
 for(const sel of ['#search','#from','#to','#type','#filter'])$(sel).value='';
 if(n)$('#filter').value=n;
 $('#notice').textContent='';overview();
}
function csv(){
 const headers=tab==='Customers'?['Customer','Email','Phone','Accounts']:tab==='Accounts'?['Customer','Account number','Type','Balance']:['Time UTC','Type','Account','Other account','Amount INR','Balance after','Reference'];
 const quote=x=>{let s=String(x??'');if(typeof x==='string'&&/^[\s]*[=+@-]/.test(s))s="'"+s;return '"'+s.replaceAll('"','""')+'"'};
 const link=document.createElement('a');link.href=URL.createObjectURL(new Blob(['\uFEFF'+[headers,...records].map(row=>row.map(quote).join(',')).join('\r\n')],{type:'text/csv;charset=utf-8'}));link.download='Bank-'+tab+'.csv';link.click();setTimeout(()=>URL.revokeObjectURL(link.href),1000);
}

const field=(key,label,value='',attrs='')=>`<label>${label}<input required name="${key}" value="${esc(value)}" ${attrs}></label>`;
const select=(key,label,choices)=>`<label>${label}<select required name="${key}">${choices}</select></label>`;
const pair=(label,value)=>`<div class="receipt"><span>${label}</span><strong>${esc(value)}</strong></div>`;
const submit=label=>`<button type="submit" class="primary">${label}</button>`;
function show(title,body,buttons){
 $('#heading').textContent=title;$('#fields').innerHTML=body;$('#buttons').innerHTML=buttons;$('#error').textContent='';
 if(!modal.open)modal.showModal();
}
function receipt(t){
 if(!t)return;
 action='receipt';
 show('Transaction receipt',`<small>Bank · Local branch</small><div class="total">${money(t.amount)}</div>`+pair('Status','Recorded')+pair('Type',tags[t.transactionType])+pair('Account',account(t.accountId)?.accountNumber)+(t.counterpartyId?pair('Other account',account(t.counterpartyId)?.accountNumber):'')+pair('Date',when(t))+pair('Balance after',money(t.balanceAfter))+pair('Reference',t.reference)+'<small>Local record only. No external funds were moved.</small>',btn('cancel','Close')+btn('print','Print / Save PDF','','primary'));
}
function edit(kind,n,values={}){
 const need=kind==='transfer'?2:['withdraw','deposit'].includes(kind)?1:0;
 if((need||kind==='account')&&!customers.length)return show('Add a customer first','<p>Create a customer profile to open an account.</p>',btn('customer','New customer','','primary'));
 if(accounts.length<need)return show('Account required',need===2?'Open two accounts before transferring.':'Open an account before recording a payment.',btn('account','Open account','','primary'));
 action=kind;id=n;pending=null;
 const c=customers.find(x=>x.id===n),a=account(n),editing=kind==='edit';
 const labels={customer:n?'Edit customer':'New customer',account:'Open account',edit:'Edit account',deposit:'Deposit',withdraw:'Withdraw',transfer:'Transfer',delete:'Delete record?'};
 let fields='';
 if(kind==='customer'){
   fields=field('name','Full name',c?.name,'maxlength="100" pattern=".*\\S.*"')+field('phone','Mobile number',c?.phone,'type="tel" maxlength="16"')+field('email','Email',c?.email,'type="email" maxlength="254"');
 }else if(kind==='account'||editing){
   fields=select('customerId','Customer',options(editing?customers.filter(x=>x.id===a.customerId):customers,x=>x.name+' · '+x.phone))+field('accountNumber','Account number',editing?a.accountNumber:Array.from(crypto.getRandomValues(new Uint32Array(3)),v=>String(v%9000+1000)).join(''),'maxlength="32"')+field('accountType','Account type',editing?a.accountType:'Savings','maxlength="32" list="types"')+'<datalist id="types"><option>Savings</option><option>Current</option><option>Salary</option></datalist>';
 }else if(kind==='delete'){
   fields='Delete '+esc(tab==='Accounts'?a.accountNumber:c.name)+'? Only unused records can be removed. This cannot be undone.';
 }else{
   fields=select('source',kind==='transfer'?'From account':'Account',options(accounts,caption))+(kind==='transfer'?select('toAccountId','To account',''):'')+field('amount','Amount in INR',values.amount,'type="number" min="0.01" step="0.01" max="9999999999999.99" placeholder="0.00"');
 }
 show(labels[kind],fields,btn('cancel','Cancel')+submit(need?'Review':kind==='delete'?'Delete':'Save'));
 if(kind==='account'&&n)form.elements.customerId.value=n;
 if(values.source)form.elements.source.value=values.source;
 if(kind==='transfer'){
   const update=()=>form.elements.toAccountId.innerHTML=options(accounts.filter(x=>x.id!==+form.elements.source.value),caption);
   form.elements.source.onchange=update;update();
   if(values.toAccountId)form.elements.toAccountId.value=values.toAccountId;
 }
}
modal.oncancel=e=>{if(posting)e.preventDefault()};
document.onclick=async e=>{
 const b=e.target.closest('[data-do]');if(!b||posting)return;
 const kind=b.dataset.do,n=+b.dataset.id||null;
 if(nav.includes(kind))return view(kind);
 switch(kind){
   case 'logout':
     try{await request('/logout','POST');location.replace('/signin.html')}
     catch{$('#notice').textContent='Sign out failed. Check your connection.'}
     break;
   case 'check':
     try{
       const report=await request('/reconciliation');
       action='receipt';
       show('Ledger reconciliation',pair('Checked',new Date(report.checkedAt).toLocaleString('en-IN'))+
        pair('Accounts',report.accounts)+pair('Ledger entries',report.entries)+
        pair('Balance mismatches',report.balanceErrors)+pair('Unmatched transfers',report.pairErrors)+
        '<p class="hint">'+(report.balanceErrors||report.pairErrors?'Review discrepancies before posting.':'Account totals agree with the ledger. All transfer pairs match.')+'</p>',
        btn('cancel','Close')+btn('print','Save report','','primary'));
     }catch{$('#notice').textContent='Could not reconcile. Check the connection.'}
     break;
   case 'theme':theme(!document.body.classList.contains('dark'));break;
   case 'return':goBack();break;
   case 'span':days=n;flow();break;
   case 'day':view('Statements');$('#from').value=$('#to').value=b.dataset.id;render();break;
   case 'hide':hidden=!hidden;overview();break;
   case 'refresh':refresh(true);break;
   case 'cancel':modal.close();break;
   case 'back':edit(action,null,pending);break;
   case 'clear':view(tab);break;
   case 'statement':view('Statements',n);break;
   case 'receipt':receipt(entries.find(t=>t.id===n));break;
   case 'print':window.print();break;
   case 'next':page++;render();break;
   case 'prev':page--;render();break;
   case 'csv':csv();break;
   default:edit(kind,n);
 }
};
form.onsubmit=async e=>{
 e.preventDefault();if(posting||action==='receipt')return;
 const cash=['transfer','withdraw','deposit'].includes(action);
 let data=Object.fromEntries(new FormData(form)),path,method='POST';
 if(cash&&!pending){
   const src=account(data.source),dst=account(data.toAccountId),amt=Number(data.amount);
   if(!src||(action==='transfer'&&!dst)){ $('#error').textContent='Account unavailable. Please refresh.';return }
   if(action!=='deposit'&&amt>src.balance){$('#error').textContent='Insufficient funds. Available '+money(src.balance);return}
   pending={...data,key:crypto.randomUUID()};
   return show('Review '+action,'<div class="total">'+money(amt)+'</div>'+pair(action==='deposit'?'To':'From',owner(src)+' · '+src.accountNumber)+(dst?pair('To',owner(dst)+' · '+dst.accountNumber):'')+pair('Projected balance',money(src.balance+(action==='deposit'?amt:-amt)))+'<p class="hint">Confirm the account and amount before recording this '+action+'.</p>',btn('back','Edit')+submit('Confirm '+action));
 }
 if(cash){path='/account/'+pending.source+'/'+action;data={amount:pending.amount};if(action==='transfer')data.toAccountId=Number(pending.toAccountId)}
 else if(action==='delete'){path=(tab==='Accounts'?'/account/':'/customers/')+id;method='DELETE';data=undefined}
 else{
   path=action==='customer'?'/customers':'/account';
   if(data.customerId)data.customerId=Number(data.customerId);
   if(action==='edit'||(action==='customer'&&id)){path+='/'+id;method='PUT'}
 }
 posting=true;const send=$('#buttons button[type=submit]');send.disabled=true;
 try{
   const saved=await request(path,method,data,cash?pending.key:null);
   modal.close();await refresh(true);
   if(cash)receipt(Array.isArray(saved)?saved[0]:saved);
   else if(action==='customer'&&!id)show('Customer added',pair('Name',saved.name)+pair('Customer ID',saved.id),btn('cancel','Done')+btn('account','Open account',saved.id,'primary'));
   else if(action==='account'||action==='edit')view('Accounts');
   else $('#notice').textContent='Changes saved.';
 }catch(err){
   $('#error').textContent=err.message;
   if(cash&&err instanceof TypeError){$('#error').textContent='Connection lost. Check the statement before trying again.';$('#buttons').innerHTML=btn('cancel','Close')}
 }finally{posting=false;send.disabled=false}
};
for(const key of ['search','filter','type','from','to'])$('#'+key).oninput=()=>{page=0;render()};
async function start(){
  const r=await fetch('/session',{cache:'no-store'});
  session=await r.json();
  if(!session.user)return location.replace('/signin.html');
  document.body.classList.toggle('readonly',session.user==='auditor');
  $('#role').textContent=session.user==='auditor'?'Auditor · Read only':'Operator · Branch operations';
  await refresh(true);
  let lastAction=Date.now();
  for(const event of ['pointerdown','keydown','scroll'])document.addEventListener(event,()=>lastAction=Date.now(),true);
  setInterval(()=>{
    if(Date.now()-lastAction>14*60*1000){
      document.body.replaceChildren();
      request('/logout','POST').catch(()=>{}).finally(()=>location.replace('/signin.html?expired'));
    }else if(!document.hidden&&!modal.open&&!posting)refresh();
  },10000);
}
window.addEventListener('pageshow',e=>{if(e.persisted)location.reload()});
start().catch(()=>$('#notice').textContent='Bank is unavailable. Restart the service and reload.');
