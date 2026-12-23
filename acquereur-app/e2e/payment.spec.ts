import { test, expect, Page } from '@playwright/test';
const order={commandeId:'08000000-0000-0000-0000-000000000000',produit:'ATLAS_PRO',montant:850000,typePaiement:'EN_LIGNE'};
const now=new Date().toISOString();
const initial={...order,transactionId:'18000000-0000-0000-0000-000000000000',
  creeLe:now,majLe:now,carteMasquee:'400000******0002',montantRembourse:0,operation:null};

async function scenario(page:Page,state='EN_ATTENTE',options:{expired?:boolean;refusal?:string;otpInvalid?:boolean}={}){
  const errors:string[]=[];
  page.on('pageerror',err=>errors.push(err.name));
  let calls=0, reads=0, refunds=0, cancels=0, confirmations=0;
  const payment={...initial,statut:state,codeRefus:state==='REFUSEE'?(options.refusal??'SOLDE_INSUFFISANT'):null,
    otpFin:new Date(Date.now()+(options.expired?-1000:300000)).toISOString()};
  const day={date:now.slice(0,10),totaux:[{statut:'EN_ATTENTE',nombre:3,montant:1850000},{statut:'AUTORISEE',nombre:2,montant:1700000},{statut:'REFUSEE',nombre:1,montant:150000},{statut:'CAPTUREE',nombre:1,montant:850000}],net:850000};
  await page.route('**/api/**',async route=>{
    const req=route.request();
    const path=new URL(req.url()).pathname;
    const ok=(json:unknown)=>route.fulfill({json});
    if(path==='/api/auth/login')return ok({token:'test',passwordChangeRequired:false});
    if(!req.headers()['accept-language']||!req.headers()['authorization'])return route.fulfill({status:401});
    if(path.endsWith('/produits'))return ok([{id:'ATLAS_PRO',prix:820000,livraison:30000}]);
    if(path.includes('/commandes')&&!path.endsWith('/paiement'))return ok({...order,transactionId:calls?payment.transactionId:null});
    if(path.endsWith('/paiement')){calls++;await new Promise(resolve=>setTimeout(resolve,200));return ok(payment)}
    if(path.endsWith('/otp')){
      confirmations++;
      payment.statut=options.otpInvalid?'REFUSEE':'AUTORISEE';
      payment.codeRefus=options.otpInvalid?'OTP_INVALIDE':null;
      return ok(payment)
    }
    if(path.includes('/dashboard/'))return ok({jours:Array.from({length:7},(_,i)=>({...day,date:new Date(Date.now()-(6-i)*86400000).toISOString().slice(0,10),net:(i+1)*100000})),refus:{SOLDE_INSUFFISANT:1},enAttente:0});
    if(path.includes('/releves/'))return ok(day);
    if(path.endsWith('/commercant/transactions'))return ok({transactions:[payment],total:1,pages:1});
    if(path.endsWith('/remboursements')){refunds++;payment.statut='REMBOURSEE';payment.montantRembourse=req.postDataJSON().montant;return ok(payment)}
    if(path.endsWith('/annulation')){cancels++;payment.statut='ANNULEE';return ok(payment)}
    if(path.includes('/commercant/transactions/'))return ok({paiement:payment,historique:[{statut:payment.statut,dateHeure:now}]});
    if(path.includes('/transactions/')){reads++;payment.statut='ANNULEE';return ok(payment)}
    return route.fulfill({status:404});
  });
  await page.goto('/boutique');
  await expect(page).toHaveURL(/connexion$/);
  await page.locator('[formcontrolname=phone]').fill('0600000000');
  await page.locator('[formcontrolname=password]').fill('test');
  await page.locator('form button').click();
  await expect(page.locator('article')).toBeVisible();
  return ()=>({calls,reads,refunds,cancels,confirmations,errors});
}

async function checkout(page:Page){
  await page.locator('article button').click();
  await expect(page.locator('.bank-card')).toBeVisible();
  await page.evaluate(()=>document.fonts.ready);
}

async function pay(page:Page){
  await page.locator('[formcontrolname=numero]').fill('4000000000000002');
  await page.locator('[formcontrolname=holder]').fill('TEST');
  await page.locator('[formcontrolname=expiration]').fill('12/45');
  await page.locator('[formcontrolname=cvv]').fill('000');
  await page.locator('form button[type=submit]').evaluate((btn:HTMLButtonElement)=>{btn.click();btn.click()});
  await expect(page.locator('ct-result')).toBeVisible();
  expect(await page.evaluate(()=>Object.keys(localStorage).sort())).toEqual(['ct-lang','ct-theme']);
}

test('validation, double clic, OTP et autorisation',async({page})=>{
  const state=await scenario(page,'OTP_REQUIS');
  await checkout(page);
  await page.locator('form button[type=submit]').click();
  expect(state().calls).toBe(0);
  await pay(page);
  await page.locator('.digits input').fill('000000');
  await page.locator('ct-result form button').click();
  await expect(page.locator('.accepted')).toBeVisible();
  expect(state().calls).toBe(1);
  expect(state().errors).toEqual([]);
});

test('défi déjà expiré, seule une consultation est possible',async({page})=>{
  const state=await scenario(page,'OTP_REQUIS',{expired:true});
  await checkout(page);
  await pay(page);
  await expect(page.locator('ct-result')).toContainText('Code expiré');
  await expect(page.locator('.digits input')).toHaveCount(0);
  await expect(page.locator('.accepted')).toHaveCount(0);
  await page.locator('ct-result button').click();
  await expect(page.locator('[data-status=ANNULEE]')).toBeVisible();
  expect(state()).toMatchObject({calls:1,confirmations:0,reads:1,errors:[]});
});

test('code incorrect, motif affiché et saisie effacée',async({page})=>{
  const state=await scenario(page,'OTP_REQUIS',{otpInvalid:true});
  await checkout(page);
  await pay(page);
  await page.locator('.digits input').fill('000000');
  await page.locator('ct-result form button').click();
  await expect(page.locator('ct-result')).toContainText('Code incorrect');
  await expect(page.locator('.digits input')).toHaveCount(0);
  await expect(page.locator('.accepted')).toHaveCount(0);
  expect(state()).toMatchObject({calls:1,confirmations:1,errors:[]});
});

test('refus pour carte bloquée sans nouvelle soumission',async({page})=>{
  const state=await scenario(page,'REFUSEE',{refusal:'CARTE_BLOQUEE'});
  await checkout(page);
  await pay(page);
  await expect(page.locator('ct-result')).toContainText('Carte bloquée');
  await expect(page.locator('[formcontrolname=numero]')).toHaveCount(0);
  await expect(page.locator('.accepted')).toHaveCount(0);
  expect(state()).toMatchObject({calls:1,confirmations:0,errors:[]});
});

test('attente puis annulation sans deuxième paiement',async({page})=>{
  const state=await scenario(page);
  await checkout(page);await pay(page);
  await expect(page.locator('.accepted')).toHaveCount(0);
  await page.locator('ct-result button').click();
  await expect(page.locator('[data-status=ANNULEE]')).toBeVisible();
  expect(state().calls).toBe(1);
  expect(state().reads).toBe(1);
});

test('refus et RTL sur téléphone',async({page})=>{
  await page.setViewportSize({width:390,height:844});
  await scenario(page,'REFUSEE');
  await checkout(page);
  await page.locator('select').selectOption('ar');
  await page.locator('ct-preferences button').nth(1).click();
  await expect(page.locator('html')).toHaveAttribute('dir','rtl');
  await expect(page.locator('html')).toHaveAttribute('data-theme','dark');
  expect(await page.evaluate(()=>document.body.scrollWidth<=innerWidth)).toBe(true);
  await pay(page);
  await expect(page.locator('[data-status=REFUSEE]')).toBeVisible();
  await expect(page.locator('ct-result')).toContainText('الرصيد');
});

for(const status of ['CAPTUREE','AUTORISEE']){
  test('historique et action '+status,async({page})=>{
    const state=await scenario(page,status);
    await page.locator('a[href="/commercant/dashboard"]').click();
    await expect(page.locator('.metrics article')).toHaveCount(4);
    await page.locator('nav a[href="/commercant/transactions"]').click();
    await expect(page.locator('tbody tr')).toHaveCount(1);
    await page.locator('td:last-child button').click();
    if(status==='CAPTUREE'){
      await page.locator('.choices button').last().click();
      await page.locator('dialog input').fill('10000');
      await expect(page.locator('.foot button').last()).toBeDisabled();
      await page.locator('dialog input').fill('100,50');
    }
    await page.locator('.foot button').last().click();
    await expect(page.locator('dialog ct-status').first()).toContainText(status==='CAPTUREE'?'Remboursée':'Annulée');
    expect(state().refunds+state().cancels).toBe(1);
    expect(state().errors).toEqual([]);
  });
}

test('contrôle visuel des écrans sans saisie sensible',async({page})=>{
  const state=await scenario(page);
  await checkout(page);
  async function verifyImages(name:string){
    await page.evaluate(()=>document.fonts.ready);
    const valid=await page.locator('img:visible').evaluateAll(async nodes=>{
      for(const node of nodes){
        const image=node as HTMLImageElement;
        await image.decode();
        if(!image.naturalWidth||!image.clientWidth||!image.clientHeight)return false;
      }
      return true;
    });
    expect(valid).toBeTruthy();
    expect(await page.evaluate(()=>document.body.scrollWidth<=innerWidth)).toBe(true);
    if(process.env['CT_VISUAL'])await page.screenshot({path:'/tmp/ct-'+name+'.png',fullPage:true});
  }
  await verifyImages('checkout');
  await page.locator('a[href="/commercant/dashboard"]').click();
  await expect(page.locator('.metrics article')).toHaveCount(4);
  await verifyImages('merchant');
  await page.setViewportSize({width:390,height:844});
  await page.locator('select').first().selectOption('ar');
  await expect(page.locator('html')).toHaveAttribute('dir','rtl');
  await verifyImages('rtl');
  expect(state().errors).toEqual([]);
});
