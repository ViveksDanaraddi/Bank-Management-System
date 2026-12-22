const $=s=>document.querySelector(s), modal=$('dialog'), form=$('form');
const esc=x=>String(x??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;');
const money=x=>Number(x).toLocaleString('en-IN',{style:'currency',currency:'INR'});
let customers=[],accounts=[],entries=[],tab='Accounts',action,id;
const owner=a=>customers.find(c=>c.id===a.customerId)?.name||'';
const account=n=>accounts.find(a=>a.id===Number(n));
const button=(name,text,n)=>'<button data-action="'+name+'" data-id="'+n+'">'+text+'</button>';
const options=(rows,caption)=>rows.map(r=>'<option value="'+r.id+'">'+esc(caption(r))+'</option>').join('');
const caption=a=>a.accountNumber+' · '+owner(a)+' · '+money(a.balance);
async function request(path,method='GET',data){
  const r=await fetch(path,{method,headers:{'Content-Type':'application/json'},body:JSON.stringify(data)});
  const value=r.headers.get('content-type')?.includes('json')?await r.json():await r.text();
  if(!r.ok)throw Error(value.errors?Object.entries(value.errors).map(([k,v])=>k+' '+v).join(', '):value.message||'Request failed ('+r.status+')');
  return value;
}
async function refresh(note=''){
  try{
    [customers,accounts,entries]=await Promise.all(['/customers','/account','/transactions'].map(p=>request(p)));
    $('#total').textContent=money(accounts.reduce((s,a)=>s+Math.round(a.balance*100),0)/100);
    $('#stats').textContent=customers.length+' customers   ·   '+accounts.length+' accounts';
    const f=$('#filter'), old=f.value;
    f.innerHTML='<option value="">All accounts</option>'+options(accounts,caption);
    if(account(old))f.value=old;
    $('aside').querySelectorAll('button').forEach(b=>b.disabled=accounts.length<(b.dataset.action==='transfer'?2:1));
    render();
    $('#message').textContent=note;
  }catch(e){$('#message').textContent=note+' Unable to refresh. Check the server before retrying.'}
}
function render(){
  document.querySelectorAll('nav button').forEach(b=>b.classList.toggle('active',b.dataset.tab===tab));
  const history=tab==='Transactions',person=tab==='Customers'||!customers.length;
  $('#filter').hidden=!history;
  $('#add').hidden=history;
  $('#add').textContent=person?'+ Add customer':'+ Open account';
  $('#add').dataset.action=person?'customer':'account';
  const q=$('#search').value.trim().toLowerCase();
  const matches=(...v)=>v.join(' ').toLowerCase().includes(q);
  let heads,rows;
  if(history){
    heads=['Date & time','Account','Activity','Amount','Balance after','Reference'];
    rows=entries.filter(t=>(!$('#filter').value||t.accountId===Number($('#filter').value))&&matches(t.reference,t.transactionType,account(t.accountId)?.accountNumber,t.amount)).map(t=>{
      const debit=['WITHDRAW','TRANSFER_OUT'].includes(t.transactionType);
      return [new Date(t.createdAt).toLocaleString('en-IN'),esc(account(t.accountId)?.accountNumber),
        esc(t.transactionType.replace('_',' '))+(t.counterpartyId?'<small>'+esc(account(t.counterpartyId)?.accountNumber)+'</small>':''),
        '<strong style="font-size:15px" class="'+(debit?'negative':'positive')+'">'+(debit?'−':'+')+money(t.amount)+'</strong>',money(t.balanceAfter),
        '<small title="'+esc(t.reference)+'">'+esc(t.reference.slice(0,8))+'</small>'];
    });
  }else if(tab==='Customers'){
    heads=['Customer','Email','Phone','Accounts','Actions'];
    rows=customers.filter(c=>matches(c.name,c.phone,c.email)).map(c=>[esc(c.name),esc(c.email),esc(c.phone),accounts.filter(a=>a.customerId===c.id).length,button('customer','Edit',c.id)+button('delete','Delete',c.id)]);
  }else{
    heads=['Account number','Customer','Type','Balance','Actions'];
    rows=accounts.filter(a=>matches(a.accountNumber,owner(a),a.accountType)).map(a=>[esc(a.accountNumber),esc(owner(a)),esc(a.accountType),money(a.balance),button('history','Statement',a.id)+button('account','Edit',a.id)+button('delete','Delete',a.id)]);
  }
  $('#list').innerHTML=rows.length?'<table><thead><tr>'+heads.map(s=>'<th>'+s+'</th>').join('')+'</tr></thead><tbody>'+rows.map(row=>'<tr>'+row.map(s=>'<td>'+s+'</td>').join('')+'</tr>').join('')+'</tbody></table>':
    '<div class="empty">'+(q?'No matching records.':history?'No transactions yet.':!customers.length?'Add a customer to open your first account.':'Open an account to start recording transactions.')+'</div>';
}
function view(name,n){
  tab=name;$('#search').value='';$('#filter').value=n||'';render();
}
const input=(key,label,v='',attrs='')=>'<label>'+label+'<input required name="'+key+'" value="'+esc(v)+'" '+attrs+'></label>';
const select=(key,label,opts)=>'<label>'+label+'<select required name="'+key+'">'+opts+'</select></label>';
function edit(kind,n){
  action=kind;id=n;
  $('#error').textContent='';
  const c=customers.find(x=>x.id===n),a=account(n);
  const heading={customer:n?'Edit customer':'Add customer',account:n?'Edit account':'Open account',deposit:'Deposit',withdraw:'Withdraw',transfer:'Transfer',delete:'Delete record?'};
  $('h2').textContent=heading[kind];
  let fields;
  if(kind==='customer')fields=input('name','Full name',c?.name,'maxlength="100"')+input('email','Email',c?.email,'type="email"')+input('phone','Phone',c?.phone,'type="tel"');
  else if(kind==='account')fields=select('customerId','Customer',options(a?customers.filter(x=>x.id===a.customerId):customers,x=>x.name+' · '+x.phone))+input('accountNumber','Account number',a?.accountNumber,'maxlength="32"')+input('accountType','Account type',a?.accountType||'Savings');
  else if(kind==='delete')fields='<p>Delete '+esc(tab==='Accounts'?a.accountNumber:c.name)+'? This cannot be undone.</p>';
  else fields=select('source',kind==='transfer'?'From':'Account',options(accounts,caption))+(kind==='transfer'?select('toAccountId','To',''):'')+input('amount','Amount (₹)','','type="number" min="0.01" step="0.01" max="9999999999999.99"');
  $('#fields').innerHTML=fields;
  if(kind==='transfer'){
    const update=()=>form.elements.toAccountId.innerHTML=options(accounts.filter(x=>x.id!==Number(form.elements.source.value)),caption);
    form.elements.source.onchange=update;update();
  }
  modal.showModal();
}
document.addEventListener('click',event=>{
  const b=event.target.closest('button');if(!b||b.disabled)return;
  const {action:kind,tab:name,id:n}=b.dataset;
  if(name)view(name);
  else if(kind==='refresh')refresh();
  else if(kind==='history')view('Transactions',n);
  else if(kind)edit(kind,Number(n)||null);
});
$('#search').oninput=render;$('#filter').onchange=render;
$('#cancel').onclick=()=>modal.close();
form.onsubmit=async event=>{
  event.preventDefault();
  if($('#submit').disabled)return;
  const data=Object.fromEntries(new FormData(form));
  let path,method='POST';
  if(action==='delete'){path=(tab==='Accounts'?'/account/':'/customers/')+id;method='DELETE'}
  else if(['customer','account'].includes(action)){
    path=action==='account'?'/account':'/customers';
    if(data.customerId)data.customerId=Number(data.customerId);
    if(id){path+='/'+id;method='PUT'}
  }else{
    path='/account/'+data.source+'/'+action;
    if(action==='transfer'){
      data.toAccountId=Number(data.toAccountId);
      if(!confirm('Transfer '+money(data.amount)+' from '+account(data.source).accountNumber+' to '+account(data.toAccountId).accountNumber+'?'))return;
    }
    delete data.source;
  }
  $('#submit').disabled=true;$('#cancel').disabled=true;
  try{
    const result=await request(path,method,method==='DELETE'?undefined:data);
    modal.close();
    if(action==='customer'&&!id&&tab==='Accounts')view('Accounts');
    const ref=(Array.isArray(result)?result[0]:result)?.reference;
    await refresh(ref?'Recorded · '+ref:'Saved successfully.');
  }catch(e){$('#error').textContent=e.message}
  finally{$('#submit').disabled=false;$('#cancel').disabled=false}
};
refresh();
