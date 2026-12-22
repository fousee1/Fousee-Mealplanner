# Meal Planner & Shopping List: full rebuild handoff (21 Dec 2026)

## 0. Instructions to the AI
- Rebuild this app from scratch using this file. **Do not assume.** When something is open or unclear, ask one question at a time.
- Precedence: section 2 onward (latest decisions) > Appendix A prototype code > spreadsheet history.
- The user has no prior Android experience. Explain setup and deployment steps plainly.
- Tell the user up front about any requirement you cannot deliver, and any cost.

## 1. Goal and users
A shared meal plan and shopping list for two people (the user and spouse), both on Android, with live sync. Pick meals from pictures; the app builds the week's list, subtracts what is at home, and finds price-match deals. It must lighten the mental load and be designed with ADHD in mind: few decisions, clear next step, pictures first, few taps, gentle prompts, one tap for the common case. It may later grow into a home management app.
Offline use is not needed. Both use Google Calendar. The user wants to avoid paid tools unless necessary.

## 2. Weekly rhythm
- Shop Tuesday (Superstore student points). Busy Tuesday means weekend shopping and losing the points.
- Cook Sunday afternoon for Sun/Mon/Tue dinners; cook Wednesday for Wed/Thu/maybe Fri. Wednesday meals must be low effort.
- Sunday dinner is always chicken salad.
- Tuesday evening is garbage and recycling.
- Long commute to Mississauga, hence meal prep.
- Run-out items are currently added to Google Keep by voice through Google Home.

## 3. Requirements
### Meals
- Browse as picture thumbnails, like recipe sites.
- Add by pasting a recipe link or photographing a printed recipe; AI extracts ingredients and exact amounts. Never invent amounts.
- Picture: the online recipe's photo when there is one, otherwise the user's own photo.
- Meals needing Beano show a star next to the picture.
- Diet: low FODMAP. No garlic (garlic-infused oil is fine); crispy onions sometimes.
### Week plan
- Week view, M T W T F S S down the left; empty and filled days coloured differently; fast day selection.
- **Exactly one meal per day.** No "add another". Dragging onto an occupied day moves the other meal.
- Per meal: Swap and Suggest another.
- Weekly energy prompt: 0-10 drag wheel pop-up at the start of planning.
- Servings default 4 (2 dinner + 2 next-day lunch); 3 if one person eats out; 2 for a one-night meal.
- Read calendars; when an event is coming, suggest reducing that day's meals.
- Save each week to history as "Week of <date>" and learn from it.
### Suggestions
- Suggest a fresh week. Alternate proteins (ground beef, chicken, steak, ground chicken) and carbs (rice, pasta, orzo, quinoa); no back-to-back repeat of main items, unless a deal or simpler shop justifies it (say why). Never the same meal twice in a row.
- Learn from shopping and meal choices (expect about a month of data).
### Shopping list
- Built from planned meals minus inventory; run-out items included.
- Broken out by store; about 90% of trips are Superstore.
- Superstore sections in walking order: Produce, Bakery, Non-perishable, Garden, Fridge, Beer Store, Freezer, Pharmacy.
- Check off when it goes in the cart, which adds it to inventory; option to change the quantity bought.
- No receipt scanning.
### Inventory
- Exact quantities (buy 5 cucumbers, use 2, 3 remain); auto-deduct when a meal is marked cooked.
- Long-lasting staples (oil, flour): no amounts; ask weekly "still have it?" only if a planned meal needs it.
- Nice to have: expiry dates for bulky long-life items (typed or camera scan); at planning time flag items expiring within about a month and suggest a meal that uses them.
### Price matching
- Reebee local flyers, Superstore price match; only items on this week's list; identical brand, size and weight.
- Output a cashier-ready list to show at checkout.
- Accepted stores (make editable; source was a 2024 Facebook post, verify): Food Basics, Freshco, No Frills, Shoppers, Sobeys, Walmart, Zehrs, Metro, Giant Tiger, Costco.
- Reebee has no public API. The data source is unsolved.
### Later phases
Phase 2: recurring reminders (garbage day) tied to the calendar. Phase 3: home management and chores.

## 4. Data model (suggested, not yet approved by the user)
Meal{id,name,photo,needsBeano,servings,ingredients[{name,qty,unit}]} · PlanDay{date,mealId,servings,cooked,whoIsOut} · Week{start,energy,days} · Inventory{name,qty,unit,isStaple,expiry} · ListItem{name,qty,store,section,checked} · Store{name,priceMatchEligible}

## 5. Where the prototype stands (Appendix A)
One HTML file with Plan, Meals, List, Pantry and History tabs, published as a Claude artifact.
- **Blocker:** the artifact cannot be shared with the spouse on the user's plan, so two-phone sync has not been achieved in practice. The user asked whether an APK is possible.
- An earlier version had buttons that did not work. The latest version is not confirmed working.
- It uses Claude-only calls (claude.use "sample" for AI, "db" for sync/storage). These must be replaced.
- Missing: calendar, flyers/price match, expiry, staples, recipe link import, Keep paste import, drag wheel (it has a slider).
- Differs from requirements: pantry deducts 1 unit per ingredient per meal, not real amounts; one person out sets 2 servings (should be 3).

## 6. Open items
Platform (APK, installable web app, or other); sync backend; flyer data source; Google Keep access (official API likely unusable on personal accounts; pasting the list is the fallback); calendar access for both people; personal vs Workspace Google account. Still to come from the user: go-to meal plan, cooking plan, printed recipes.

## 7. Source data notes
Sheet ingredients are mostly names only; amounts are in printed recipes. In the food list, struck-through (~~) items under day headings are meals actually eaten (use to learn habits); other struck-through items are past purchases. Spreadsheet numbers like 45360 are Excel date serials. The "Serving size modifier" sheet contains test-like entries (e.g. bleach in a recipe), so do not seed recipes from it.

## Appendix A: current prototype source
````html
<!doctype html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>Meal Planner</title>
<style>
:root{--bg:#faf7f2;--card:#fff;--tx:#2a2622;--mu:#7a7168;--ac:#2f7d5b;--ac2:#e8f3ed;--bd:#e6dfd5;--wa:#c2571a;--tl:86%;--ts:45%;box-sizing:border-box;padding-top:env(safe-area-inset-top,0px);padding-bottom:env(safe-area-inset-bottom,0px)}
@media(prefers-color-scheme:dark){:root:not([data-theme="light"]){--bg:#1b1917;--card:#262321;--tx:#f0ebe4;--mu:#a39a8f;--ac:#5cb88c;--ac2:#243a30;--bd:#3a3531;--wa:#e8895a;--tl:28%;--ts:25%}}
:root[data-theme="dark"]{--bg:#1b1917;--card:#262321;--tx:#f0ebe4;--mu:#a39a8f;--ac:#5cb88c;--ac2:#243a30;--bd:#3a3531;--wa:#e8895a;--tl:28%;--ts:25%}
*{box-sizing:border-box}html{scroll-padding-top:env(safe-area-inset-top,0px)}
body{margin:0;background:var(--bg);color:var(--tx);font:16px/1.4 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;padding-bottom:84px}
main{max-width:600px;margin:0 auto;padding:16px}
h1{font-size:22px;margin:4px 0 12px}h2{font-size:14px;margin:18px 0 8px;color:var(--mu);text-transform:uppercase;letter-spacing:.05em}
.card{background:var(--card);border:1px solid var(--bd);border-radius:14px;padding:12px 14px;margin-bottom:10px}
.row{display:flex;align-items:center;gap:10px}.sp{flex:1;min-width:0}.mu{color:var(--mu);font-size:13px}
button,select{font:inherit;border:1px solid var(--bd);background:var(--card);color:var(--tx);border-radius:10px;padding:10px 14px;min-height:44px}
select{padding:6px 8px;min-height:36px;max-width:150px}
button.p{background:var(--ac);color:#fff;border-color:var(--ac)}button.s{padding:6px 12px;min-height:36px}
button:disabled{opacity:.5}
input,textarea{font:inherit;width:100%;border:1px solid var(--bd);background:var(--card);color:var(--tx);border-radius:10px;padding:10px}
input[type=range]{padding:0;accent-color:var(--ac)}
nav{position:fixed;left:0;right:0;bottom:0;display:flex;background:var(--card);border-top:1px solid var(--bd);padding:6px 6px calc(6px + env(safe-area-inset-bottom,0px))}
nav button{flex:1;border:0;background:none;font-size:13px;color:var(--mu)}nav button.on{color:var(--ac);font-weight:600}
.chk{width:28px;height:28px;border-radius:8px;border:2px solid var(--ac);display:flex;align-items:center;justify-content:center;flex:none;color:#fff}
.chk.on{background:var(--ac)}.done{text-decoration:line-through;color:var(--mu)}
.tag{font-size:12px;background:var(--ac2);color:var(--ac);border-radius:8px;padding:2px 8px;white-space:nowrap}
.err{color:var(--wa);font-size:14px}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.mc{background:var(--card);border:1px solid var(--bd);border-radius:14px;overflow:hidden;cursor:pointer}
.mc .nm{padding:8px 10px 10px;font-size:14px;font-weight:600;line-height:1.25}
.tile,.mc img,.hero img{display:block;width:100%;aspect-ratio:4/3;object-fit:cover}
.tile{display:flex;align-items:center;justify-content:center;font-size:44px;background:hsl(var(--h) var(--ts) var(--tl))}
.hero{border-radius:16px;overflow:hidden;margin:12px 0}.hero .tile{font-size:80px}
.th{width:64px;height:64px;border-radius:10px;overflow:hidden;flex:none}.th .tile{height:64px;aspect-ratio:auto;font-size:28px}.th img{height:64px;aspect-ratio:auto}
.days{display:flex;gap:6px}.dc{flex:1;min-width:0;padding:8px 0;font-weight:700;color:var(--mu);border-style:dashed}.dc.on{background:var(--ac);color:#fff;border-color:var(--ac);border-style:solid}
.day{display:flex;gap:10px;margin-bottom:10px;align-items:stretch}.dm{flex:1;min-width:0}
.dl{width:54px;flex:none;border-radius:12px;font-weight:700;font-size:20px;line-height:1.1;display:flex;flex-direction:column;align-items:center;justify-content:center;padding:6px 0;border-style:dashed;color:var(--mu);background:var(--bg)}
.dl small{font-size:11px;font-weight:500}.dl.on{background:var(--ac);color:#fff;border-color:var(--ac);border-style:solid}.dl.td{box-shadow:0 0 0 2px var(--wa)}
.pm{padding:8px 10px;margin-bottom:6px}.pm .th{width:48px;height:48px}.pm .th .tile,.pm .th img{height:48px;font-size:22px}
.g3{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}.g3 .nm{font-size:12px;padding:6px}.g3 .tile{font-size:28px}
.gh{font-size:22px;color:var(--mu);touch-action:none;cursor:grab;padding:4px 2px;user-select:none;-webkit-user-select:none}
.ov{outline:2px solid var(--ac);outline-offset:-2px;border-radius:14px}.rp{background:#fbe3d6;color:var(--wa)}.used{opacity:.45}
.dl.out:not(.on){border-color:var(--wa);color:var(--wa);border-style:solid}.ot{border-color:var(--wa);color:var(--wa)}
.hw{font-size:13px;line-height:1.5}.hw b{color:var(--mu)}
.chips{display:flex;gap:8px;overflow-x:auto;padding:8px 0 12px}.chips button{flex:none}
</style></head><body><main id="app"></main><nav id="nav"></nav>
<script>
// Starter meals from Meal Planning.xlsx and the go-to meals in Food List.docx (ingredient names only).
const SEED=[
["Rice; Ground beef with 7 spices",["Rice","Ground beef","7 spices","Cucumber","Salt"]],
["Salad; Chicken thighs/breast",["Lettuce","Grape tomatoes","Radish","Bell peppers","Carrots","Salad dressing","Cucumber","Pecan","Goat cheese","Seeds","Chicken"]],
["BLT",["Bread","Bacon","Mayonnaise","Lettuce","Tomato"]],
["Salmon; Wild rice, veges",["Wild rice","Salmon","Bell pepper","Asparagus","Grape tomatoes"]],
["Rice; Thai style, teriyaki, pork",["Rice","Pork","Teriyaki sauce","Sesame seed","Corn","Bell peppers","Sweet chilli sauce","Chilli flakes","Ginger"]],
["Butter chicken; rice, peppers, zucchini",["Butter chicken sauce","Bell peppers","Zucchini","Rice","Chicken"]],
["Grilled cheese",["Bread","Butter","Cheese"]],
["Quinoa; chickpeas, carrots, cumin yogurt",["Quinoa","Cumin","Greek yogurt","Chickpeas","Carrots","Lime","Broth","Parsley","Black pepper","Chilli powder"]],
["Potato; Chicken, broccoli",["Potato","Chicken","Broccoli","Parmesan cheese"]],
["Pasta; Pork, rosee sauce",["Pork","Pasta","Red pasta sauce","Alfredo sauce","Bell peppers","Zucchini","Italiano seasoning","Salt"]],
["Burger; homemade ground beef and salad",["Burger bun","Ground beef","Cheese","Tomato","Lettuce","Mayonnaise","Pickle","Grape tomatoes","Radish","Bell peppers","Carrots","Salad dressing","Cucumber","Egg"]],
["Wrap; egg",["Wraps","Egg","Mayonnaise","Salt","Pepper","Lettuce"]],
["Sandwich; chicken, bacon, avo",["Sandwich bread","Bacon","Chicken","Mayonnaise","Lettuce","Tomato","Sandwich sauce"]],
["Pancakes; cottage cheese and yogurt",["Cottage cheese","Greek yogurt","Egg whites","Cinnamon","Baking powder","Whole wheat flour","Chia seeds","Maple syrup"]],
["Beans; Chilli, veges, diced tomato",["Beans","Diced tomato"]],
["Salad; Halloumi, peach, egg",["Lettuce","Grape tomatoes","Radish","Bell peppers","Carrots","Salad dressing","Cucumber","Pecan","Goat cheese","Seeds","Halloumi","Peach","Egg"]],
["Chipotle bowl; rice, chicken, beans",["Rice","Chicken thighs","Beans"]],
["Pasta; ground beef",["Pasta","Ground beef"]],
["Quesadilla; chicken breast and cheese",["Chicken breast","Cheese"]],
["Shake n Bake; chicken breast, rice, zucchini",["Chicken","Shake n Bake","Rice","Zucchini"]],
["Korean bowl; rice and ground chicken",["Rice","Ground chicken"]],
["Egg salad sandwich",["Egg","Sandwich bread"]],
["Pasta; butternut squash, chicken, goat cheese",["Pasta","Butternut squash","Chicken","Goat cheese"]]
].map((m,i)=>({id:"s"+i,name:m[0],ing:m[1].map(n=>({n}))}));
// Habits read from the struck-through meals in Food List.docx
const HABITS="Sun: chicken salad; Mon: chicken salad, butternut squash pasta, salad; Tue: chicken salad (most common), butter chicken, ground beef pasta, 7 spice ground beef, chipotle bowl; Wed: 7 spice ground beef, chipotle bowl, shake n bake chicken, ground beef pasta, butter chicken; Thu: chipotle bowl, 7 spice ground beef, butter chicken, quesadilla, shake n bake; Fri: grilled cheese, BLT, often eating out; Sat: chipotle bowl, grilled cheese, pizza, BLT";
const USUALS=["Coffee cream","Sparkling water","Eggs","Milk","Sour cream","Hummus","Big yogurt","Grape tomatoes","Cucumber","Lettuce","Bell peppers","Lemon","Mini potatoes","Ground beef","Chicken breast"];
const STORES=["Superstore","Shoppers Drug Mart","Walmart","Dollarama","Canadian Tire","Garden centre"];
const AIS=["Produce","Bakery","Non-perishable","Garden","Fridge","Beer Store","Freezer","Pharmacy"]; // Superstore walking order from the doc
const DAYS=["","Sun","Mon","Tue","Wed","Thu","Fri","Sat"];
const EMO=[["salmon","🐟"],["burger","🍔"],["pancake","🥞"],["blt","🥪"],["sandwich","🥪"],["grilled cheese","🧀"],["wrap","🌯"],["quesadilla","🫓"],["pasta","🍝"],["bowl","🥣"],["salad","🥗"],["rice","🍚"],["potato","🥔"],["bean","🫘"],["quinoa","🥣"]];
const FLT=["All","Chicken","Beef","Pork","Fish","Other"];

let S={plan:[],inv:{},got:{},custom:[],extra:[],istore:{},out:{},energy:5,beano:{}},P={};
let HIST=[],swapIdx=null,pickDay=null,pq="",tab="plan",open=null,q="",flt="All",store="Superstore",L=[],db=null,sample=null,ref=null,busy="",msg="",note="",draft="",draftPhoto=null,t=null;
const $=s=>document.querySelector(s);
const meals=()=>SEED.concat(S.custom||[]);
const meal=id=>meals().find(m=>m.id===id);
const key=n=>n.trim().toLowerCase();
const esc=s=>String(s).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const emo=m=>{const n=m.name.toLowerCase();return(EMO.find(e=>n.includes(e[0]))||[0,"🍽️"])[1]};
const HUE={Chicken:35,Beef:5,Pork:320,Fish:205,Other:140};
const hue=m=>HUE[protein(m)];
const tile=m=>P[m.id]?`<img src="${P[m.id]}" alt="">`:`<div class="tile" style="--h:${hue(m)}">${emo(m)}</div>`;
function protein(m){const n=(m.name+" "+m.ing.map(i=>i.n).join(" ")).toLowerCase();if(n.includes("chicken"))return"Chicken";if(n.includes("beef"))return"Beef";if(n.includes("pork")||n.includes("bacon"))return"Pork";if(n.includes("salmon"))return"Fish";return"Other"}
function aisle(n){n=n.toLowerCase();const t=w=>w.some(x=>n.includes(x));if(t(["frozen"]))return"Freezer";if(t(["bread","wrap","bun","bagel","baguette","khoubz","tortilla"])&&!t(["crumb"]))return"Bakery";if(t(["ibuprofen","band-aid","bandaid","cough","allergy","gravol","gas-x","nasal","ear oil"]))return"Pharmacy";if(t(["beer"]))return"Beer Store";if(t(["perlite","peat","potting","grass seed","compost","soil"]))return"Garden";if(t(["lettuce","cucumber","lemon","lime","basil","potato","pepper","tomato","carrot","radish","zucchini","asparagus","broccoli","ginger","parsley","peach","avocado","squash","kale","spinach"])&&!t(["sauce"]))return"Produce";if(t(["cheese","yogurt","cream","milk","egg","bacon","chicken","beef","pork","salmon","halloumi","hummus","butter","mayonnaise"]))return"Fridge";return"Non-perishable"}

const mon=()=>{const d=new Date();d.setHours(0,0,0,0);d.setDate(d.getDate()-((d.getDay()+6)%7));return d};
const iso=d=>d.getFullYear()+"-"+String(d.getMonth()+1).padStart(2,"0")+"-"+String(d.getDate()).padStart(2,"0");
const lab=k=>{const[y,m,d]=k.split("-");return new Date(+y,m-1,+d).toLocaleDateString("en-US",{month:"short",day:"numeric",year:"numeric"})};
function weekDoc(){const days={};ORD.forEach(d=>{days[d]=S.plan.filter(p=>p.day===d).map(p=>({id:p.mealId,name:(meal(p.mealId)||{}).name||"",servings:p.servings,cooked:!!p.cooked}))});return{title:"Week of "+lab(S.weekStart),start:S.weekStart,days,out:S.out||{},energy:S.energy,updated:Date.now()}}
function roll(){const cur=iso(mon());if(!S.weekStart){S.weekStart=cur;return true}
  if(S.weekStart!==cur){if(ref&&S.plan.length)db.doc("weeks/"+S.weekStart).set(weekDoc()).catch(()=>{});S.plan=[];S.out={};S.weekStart=cur;msg="New week started. Last week is saved in History.";return true}return false}
function learned(d){const c={};HIST.filter(w=>w.start!==S.weekStart).forEach(w=>((w.days||{})[d]||[]).forEach(x=>{c[x.id]=(c[x.id]||0)+1}));return Object.keys(c).sort((a,b)=>c[b]-c[a]).map(meal).filter(Boolean).slice(0,5)}
function sv(){clearTimeout(t);t=setTimeout(()=>{ref&&ref.set(JSON.parse(JSON.stringify(S))).catch(()=>{msg="Couldn't sync. Check you are signed in.";render()});if(ref&&S.weekStart&&S.plan.length)db.doc("weeks/"+S.weekStart).set(weekDoc()).catch(()=>{})},400)}
function save(){render();sv()}
function need(){const c={};S.plan.filter(p=>!p.cooked).forEach(p=>{(meal(p.mealId)?.ing||[]).forEach(i=>{const k=key(i.n);c[k]=c[k]||{n:i.n,c:0};c[k].c++})});return Object.values(c)}
function addPlan(id,day){S.plan.push({id:Date.now()+Math.random(),mealId:id,day:day||"",servings:(S.out&&["me","spouse"].includes(S.out[day]))?2:4,cooked:false})}
function buy(k,nd){if(S.got[k]!==undefined){S.inv[k]=S.got[k];delete S.got[k]}else{S.got[k]=S.inv[k]||0;S.inv[k]=Math.max(S.inv[k]||0,nd)}save()}
function shot(id,f){if(!f)return;const fr=new FileReader();fr.onload=()=>{const im=new Image();im.onload=()=>{const r=Math.min(1,480/Math.max(im.width,im.height)),c=document.createElement("canvas");c.width=im.width*r;c.height=im.height*r;c.getContext("2d").drawImage(im,0,0,c.width,c.height);const d=c.toDataURL("image/jpeg",.7);P[id]=d;render();ref&&db.doc("photos/"+id).set({d}).catch(()=>{msg="Photo not synced";render()})};im.src=fr.result};fr.readAsDataURL(f)}

async function suggest(){
  busy="suggest";msg="";render();
  const free=ORD.filter(d=>!hasDay(d)&&outOf(d)!=="both");
  if(sample&&free.length){try{const r=await sample.json(`Suggest one meal for each of these empty days: ${free.join(", ")}, for two people, choosing only from the list below. Never repeat a meal. Never put the same meal on neighbouring days and avoid the same main protein on neighbouring days. Days where one person eats out: ${ORD.filter(d=>["me","spouse"].includes(outOf(d))).join(", ")||"none"}. Their habits by day, taken from their past shopping list: ${HABITS}. Past weeks they actually planned: ${HIST.filter(w=>w.start!==S.weekStart).slice(0,6).map(w=>w.title+": "+ORD.map(d=>d+" "+((w.days||{})[d]||[]).map(x=>x.name).join(" + ")).join("; ")).join(" | ")||"none yet"}. Keep it simpler when energy is low (energy ${S.energy}/10). Reply ONLY with a JSON array of {"id":string,"day":"Mon|Tue|Wed|Thu|Fri|Sat|Sun"}.\n`+JSON.stringify(meals().map(m=>({id:m.id,name:m.name}))));
    (Array.isArray(r)?r:[]).forEach(x=>{const m=x&&meal(x.id);if(m&&free.includes(x.day)&&!hasDay(x.day)&&!usedIds().has(m.id)&&!adjSame(x.day,m.id,-1))addPlan(m.id,x.day)})}
  catch(e){msg="Claude was unavailable, so I filled the days from your usual meals."}}
  ORD.forEach(d=>{if(hasDay(d)||outOf(d)==="both")return;const m=pickFor(d,-1);if(m)addPlan(m.id,d)});
  busy="";save()}
async function extract(){
  if(!sample||(!draft.trim()&&!draftPhoto))return;busy="extract";msg="";render();
  try{const o={};if(draftPhoto)o.images=[draftPhoto];
    const r=await sample.json("Extract the recipe from the text and/or photo. Reply ONLY with JSON: {\"name\":string,\"servings\":number,\"ingredients\":[{\"n\":string,\"q\":number|null,\"u\":string|null}]}. Do not invent amounts that are not given.\n"+draft,o);
    if(r&&r.name&&Array.isArray(r.ingredients)){S.custom=(S.custom||[]).concat({id:"c"+Date.now(),name:r.name,ing:r.ingredients.map(i=>({n:String(i.n),q:i.q,u:i.u}))});draft="";draftPhoto=null;msg="Added "+r.name;save()}
    else msg="Couldn't read a recipe from that."}
  catch(e){msg="Extraction failed: "+(e.message||e.code)}
  busy="";render()}

function grid(){
  const ql=q.trim().toLowerCase();
  const list=meals().filter(m=>(flt==="All"||protein(m)===flt)&&(!ql||(m.name+" "+m.ing.map(i=>i.n).join(" ")).toLowerCase().includes(ql)));
  if(!list.length)return`<div class="card mu">No meals match.</div>`;
  return`<div class="grid">${list.map(m=>`<div class="mc" data-a="open" data-v="${m.id}">${tile(m)}<div class="nm">${esc(m.name)}${S.beano[m.id]?" ★":""}</div></div>`).join("")}</div>`}

function detail(){
  const m=meal(open);if(!m){open=null;return""}
  return`<button class="s" data-a="back">← Meals</button><div class="hero">${tile(m)}</div><h1>${esc(m.name)}</h1>
  <div class="row" style="flex-wrap:wrap"><button data-a="pick">📷 Photo</button><input type="file" accept="image/*" hidden data-c="shot" data-v="${m.id}"><button data-a="beano" data-v="${m.id}">${S.beano[m.id]?"★ Beano":"☆ Beano"}</button></div>
  <h2>Add to a day</h2><div class="days">${ORD.map(d=>`<button class="dc ${hasDay(d)?"on":""}" data-a="addday" data-v="${m.id}:${d}">${LET[d]}</button>`).join("")}</div>
  ${note?`<p class="tag" style="display:inline-block;margin-top:10px">${esc(note)}</p>`:""}
  <h2>Ingredients</h2><div class="card">${m.ing.map(i=>`<div class="row" style="padding:4px 0"><div class="sp">${esc(i.n)}</div><span class="mu">${i.q?esc(i.q+" "+(i.u||"")):""}</span></div>`).join("")}</div>
  ${m.id[0]==="c"?`<button class="s" data-a="rmmeal" data-v="${m.id}">Delete this meal</button>`:""}`}

const ORD=["Mon","Tue","Wed","Thu","Fri","Sat","Sun"],LET={Mon:"M",Tue:"T",Wed:"W",Thu:"T",Fri:"F",Sat:"S",Sun:"S"};
const TODAY=["Sun","Mon","Tue","Wed","Thu","Fri","Sat"][new Date().getDay()];
const DH={Sun:["salad; chicken"],Mon:["salad; chicken","butternut"],Tue:["salad; chicken","butter chicken","pasta; ground beef","7 spices","chipotle"],Wed:["7 spices","chipotle","shake n bake","pasta; ground beef","butter chicken"],Thu:["chipotle","7 spices","butter chicken","quesadilla","shake n bake"],Fri:["grilled cheese","blt"],Sat:["chipotle","grilled cheese","blt"]};
const OUTL={none:"At home",me:"Me out",spouse:"Spouse out",both:"Both out"},OUTN=["none","me","spouse","both"];
const outOf=d=>(S.out||{})[d]||"none";
const usual=d=>{const o=learned(d);(DH[d]||[]).forEach(k=>meals().forEach(m=>{if(m.name.toLowerCase().includes(k)&&!o.includes(m))o.push(m)}));return o};
const clearDay=(d,keep)=>S.plan.forEach(p=>{if(p.day===d&&p!==keep)p.day=""});
const hasDay=d=>S.plan.some(p=>p.day===d);
const adj=d=>{const i=ORD.indexOf(d);return[ORD[i-1],ORD[i+1]].filter(Boolean)};
const adjSame=(d,id,skip)=>S.plan.some((p,j)=>j!==skip&&p.mealId===id&&adj(d).includes(p.day));
const usedIds=()=>new Set(S.plan.map(p=>p.mealId));
const carb=m=>{const n=(m.name+" "+m.ing.map(i=>i.n).join(" ")).toLowerCase();return["pasta","rice","potato","quinoa","bread","wrap"].find(c=>n.includes(c))||""};
function pickFor(d,skip,cur){
  const used=S.plan.filter((p,j)=>j!==skip).map(p=>p.mealId);
  const ok=m=>m.id!==cur&&!used.includes(m.id)&&!adjSame(d,m.id,skip);
  const nm=S.plan.filter((p,j)=>j!==skip&&adj(d).includes(p.day)).map(p=>meal(p.mealId)).filter(Boolean);
  const nb=nm.map(protein),nc=nm.map(carb).filter(c=>c);
  const pref=a=>{let b=a.filter(m=>!nb.includes(protein(m))&&!nc.includes(carb(m)));if(!b.length)b=a.filter(m=>!nb.includes(protein(m)));if(!b.length)b=a.filter(m=>!nc.includes(carb(m)));return b.length?b:a};
  const u=usual(d).filter(ok),all=meals().filter(ok);
  const pool=u.length?pref(u):pref(all);return pool[Math.floor(Math.random()*pool.length)]}
const cardS=(m,U)=>`<div class="mc ${U.has(m.id)?"used":""}" data-a="padd" data-v="${m.id}">${tile(m)}<div class="nm">${esc(m.name)}${U.has(m.id)?" (in plan)":""}</div></div>`;
function pgrid(){const ql=pq.trim().toLowerCase(),U=usedIds();return`<div class="g3">${meals().filter(m=>!ql||m.name.toLowerCase().includes(ql)).map(m=>cardS(m,U)).join("")}</div>`}
function picker(d){const u=usual(d),U=usedIds();return`<div class="card"><div class="row"><b class="sp">${swapIdx!==null?"Swap meal on ":"Add to "}${d}</b><button class="s" data-a="pday" data-v="${d}">Close</button></div>${u.length?`<h2>Usual for ${d}</h2><div class="g3">${u.map(m=>cardS(m,U)).join("")}</div>`:""}<h2>All meals</h2><input data-i="pq" placeholder="Search meals" value="${esc(pq)}"><div id="pg" style="margin-top:8px">${pgrid()}</div></div>`}
function planRow(p,i){const m=meal(p.mealId);if(!m)return"";const rp=adjSame(p.day,p.mealId,i);
  return`<div class="card pm" data-pi="${i}"><div class="row"><span class="gh" data-drag="${i}" title="Drag to move">⠿</span><div class="th">${tile(m)}</div><div class="sp ${p.cooked?"done":""}"><b>${esc(m.name)}</b>${S.beano[m.id]?" ★":""}${rp?' <span class="tag rp">Repeat</span>':""}</div></div>
  <div class="row" style="margin-top:6px;flex-wrap:wrap"><button class="s" data-a="another" data-v="${i}" title="Suggest another">↻</button><button class="s" data-a="swap" data-v="${i}" title="Swap">⇄</button><span class="sp"></span><button class="s" data-a="srvc" data-v="${i}">×${p.servings}</button>${p.cooked?'<span class="tag">Done</span>':`<button class="s p" data-a="cook" data-v="${i}">✓</button>`}<button class="s" data-a="rm" data-v="${i}">✕</button></div></div>`}
function planV(){
  let h=`<h1>This week</h1><div class="card"><div class="row"><b>Energy this week</b><span class="sp"></span><b id="en">${S.energy}/10</b></div><input type="range" min="0" max="10" value="${S.energy}" data-i="energy"></div>
  <button class="p" style="width:100%;margin-bottom:12px" data-a="suggest" ${busy?"disabled":""}>${busy==="suggest"?"Thinking…":"Fill empty days with suggestions"}</button>`;
  const un=S.plan.map((p,i)=>({p,i})).filter(x=>!x.p.day&&meal(x.p.mealId));
  if(un.length){h+=`<h2>Pick a day</h2>`;un.forEach(({p,i})=>{const m=meal(p.mealId);h+=`<div class="card"><div class="row"><div class="th">${tile(m)}</div><b class="sp">${esc(m.name)}</b><button class="s" data-a="rm" data-v="${i}">✕</button></div><div class="days" style="margin-top:8px">${ORD.map(d=>`<button class="dc ${hasDay(d)?"on":""}" data-a="assign" data-v="${i}:${d}">${LET[d]}</button>`).join("")}</div></div>`})}
  ORD.forEach(d=>{const its=S.plan.map((p,i)=>({p,i})).filter(x=>x.p.day===d),hs=its.length>0,o=outOf(d);
    h+=`<div class="day" data-day="${d}"><button class="dl ${hs?"on":""} ${o==="both"?"out":""} ${d===TODAY?"td":""}" data-a="pday" data-v="${d}">${LET[d]}<small>${d}</small></button><div class="dm"><div class="row" style="margin-bottom:6px"><button class="s ${o!=="none"?"ot":""}" data-a="out" data-v="${d}">🍴 ${OUTL[o]}</button></div>${its.map(x=>planRow(x.p,x.i)).join("")}${pickDay===d||hs?"":`<button class="s" data-a="pday" data-v="${d}" style="width:100%;min-height:48px;text-align:left;color:var(--mu)">+ Add meal</button>`}</div></div>`;
    if(pickDay===d)h+=picker(d)});
  return h+`<div class="mu">One meal per day. Green day = has a meal, dashed = empty. Tap a day letter to swap its meal. Drag ⠿ to move a meal. ↻ suggests another, ⇄ swaps. 🍴 marks who's eating out (one out = 2 servings). ×4 = servings.</div>`}

function mealsV(){
  if(open)return detail();
  return`<h1>Meals</h1><input id="q" placeholder="Search meals or ingredients" value="${esc(q)}" data-i="q">
  <div class="chips">${FLT.map(f=>`<button class="s ${flt===f?"p":""}" data-a="flt" data-v="${f}">${f}</button>`).join("")}</div>
  <div class="mu" style="margin-bottom:10px">Tile colour = main protein: 🟠 chicken · 🔴 beef · 🟣 pork · 🔵 fish · 🟢 other</div>
  <div id="grid">${grid()}</div>
  <h2>Add a meal</h2><div class="card"><textarea rows="4" placeholder="Paste a recipe or ingredient list" data-i="draft">${esc(draft)}</textarea><div style="margin-top:8px"><input type="file" accept="image/*" data-c="dphoto"></div><button class="p" style="margin-top:8px;width:100%" data-a="extract" ${sample&&!busy?"":"disabled"}>${busy==="extract"?"Reading…":"Read recipe with Claude"}</button></div>`}

function listV(){
  let h=`<h1>Shopping list</h1>`;const IS=S.istore||{};
  const rows=need().filter(x=>(S.inv[key(x.n)]||0)<x.c||S.got[key(x.n)]!==undefined).map(x=>({n:x.n,c:x.c,s:IS[key(x.n)]||"Superstore"}));
  const xr=(S.extra||[]).map((x,i)=>({n:x.n,xi:i,xd:x.d,s:x.s||"Superstore"}));
  const all=rows.concat(xr);
  h+=`<div class="chips">${STORES.map(s=>{const c=all.filter(x=>x.s===s&&!(x.xi!==undefined?x.xd:S.got[key(x.n)]!==undefined)).length;return`<button class="s ${store===s?"p":""}" data-a="store" data-v="${s}">${s}${c?" ("+c+")":""}</button>`}).join("")}</div>`;
  L=all.filter(x=>x.s===store).sort((a,b)=>(store==="Superstore"?AIS.indexOf(aisle(a.n))-AIS.indexOf(aisle(b.n)):0)||a.n.localeCompare(b.n));
  if(!L.length)h+=`<div class="card mu">Nothing for ${esc(store)} yet.</div>`;
  let last="";
  L.forEach((x,i)=>{const A=aisle(x.n);if(store==="Superstore"&&A!==last){h+=`<h2>${A}</h2>`;last=A}
    const k=key(x.n),d=x.xi!==undefined?x.xd:S.got[k]!==undefined;const short=x.xi!==undefined?1:x.c-(d?S.got[k]:(S.inv[k]||0));
    h+=`<div class="card" data-a="tg" data-v="${i}"><div class="row"><div class="chk ${d?"on":""}">${d?"✓":""}</div><div class="sp ${d?"done":""}">${esc(x.n)}</div>${short>1?`<span class="tag">×${short}</span>`:""}<select data-c="mv" data-v="${i}">${STORES.map(s=>`<option ${s===x.s?"selected":""}>${s}</option>`).join("")}</select></div></div>`});
  h+=`<h2>Add an item</h2><div class="row"><input id="ex" placeholder="Add an item"><select id="exs">${STORES.map(s=>`<option ${s===store?"selected":""}>${s}</option>`).join("")}</select></div><button class="p" style="margin-top:8px;width:100%" data-a="addx">Add</button>`;
  h+=`<h2>Usuals</h2><div class="row" style="flex-wrap:wrap">${USUALS.map((u,i)=>`<button class="s" data-a="usual" data-v="${i}">${esc(u)}</button>`).join("")}</div>`;
  if((S.extra||[]).some(x=>x.d))h+=`<button class="s" style="margin-top:10px" data-a="clr">Clear done</button>`;
  return h+`<div class="mu">Only what's missing. Superstore is in your walking order. Checking an item adds it to the pantry.</div>`}

function histV(){
  let h=`<h1>History</h1><div class="card"><b>${S.weekStart?"Week of "+lab(S.weekStart):""}</b><div class="mu">This week saves automatically. A new week starts every Monday.</div></div>`;
  const past=HIST.filter(w=>w.start!==S.weekStart);
  if(!past.length)h+=`<div class="card mu">No past weeks yet. Each finished week will appear here and teach the suggestions.</div>`;
  past.forEach(w=>{h+=`<div class="card"><div class="row"><b class="sp">${esc(w.title||("Week of "+lab(w.start)))}</b><button class="s" data-a="copywk" data-v="${w.start}">Copy to this week</button></div><div class="hw">${ORD.map(d=>{const a=((w.days||{})[d]||[]);const o=(w.out||{})[d];return a.length||(o&&o!=="none")?`<div><b>${d}</b> ${a.map(x=>esc(x.name)).join(" + ")}${o&&o!=="none"?" · "+OUTL[o]:""}</div>`:""}).join("")}</div></div>`});
  return h}
const pk=()=>Object.keys(S.inv).filter(k=>S.inv[k]>0).sort();
function pantryV(){let h=`<h1>Pantry</h1>`;const ks=pk();
  if(!ks.length)h+=`<div class="card mu">Empty. Items appear here when you check them off the list.</div>`;
  ks.forEach((k,i)=>{h+=`<div class="card"><div class="row"><div class="sp">${esc(k)}</div><button class="s" data-a="pdec" data-v="${i}">−</button><b>${S.inv[k]}</b><button class="s" data-a="pinc" data-v="${i}">+</button></div></div>`});
  return h}

function render(){
  let h=tab==="plan"?planV():tab==="meals"?mealsV():tab==="list"?listV():tab==="hist"?histV():pantryV();
  if(msg)h+=`<p class="err">${esc(msg)}</p>`;
  h+=`<p class="mu">${ref?"Synced between phones.":"Not synced (sign-in needed)."}</p>`;
  $("#app").innerHTML=h;
  $("#nav").innerHTML=[["plan","Plan"],["meals","Meals"],["list","List"],["pantry","Pantry"],["hist","History"]].map(([k,l])=>`<button class="${tab===k?"on":""}" data-a="tab" data-v="${k}">${l}</button>`).join("")}

const A={
  tab:e=>{tab=e.dataset.v;open=null;msg="";note="";window.scrollTo(0,0);render()},
  open:e=>{open=e.dataset.v;note="";window.scrollTo(0,0);render()},
  back:()=>{open=null;note="";render()},
  flt:e=>{flt=e.dataset.v;render()},
  addday:e=>{const[id,d]=e.dataset.v.split(":");clearDay(d);addPlan(id,d);note="Added to "+d;save()},
  assign:e=>{const[i,d]=e.dataset.v.split(":");const it=S.plan[+i];clearDay(d,it);it.day=d;save()},
  pday:e=>{const d=e.dataset.v;if(pickDay===d){pickDay=null;swapIdx=null}else{pickDay=d;const j=S.plan.findIndex(p=>p.day===d);swapIdx=j>=0?j:null}pq="";render()},
  padd:e=>{if(swapIdx!==null&&S.plan[swapIdx])S.plan[swapIdx].mealId=e.dataset.v;else addPlan(e.dataset.v,pickDay);swapIdx=null;pickDay=null;save()},
  swap:e=>{const i=+e.dataset.v;swapIdx=i;pickDay=S.plan[i].day;pq="";render()},
  another:e=>{const i=+e.dataset.v,p=S.plan[i],m=pickFor(p.day,i,p.mealId);if(m){p.mealId=m.id;msg=""}else msg="No other meal fits that day.";save()},
  copywk:e=>{const w=HIST.find(x=>x.start===e.dataset.v);if(!w)return;ORD.forEach(d=>{if(hasDay(d))return;((w.days||{})[d]||[]).forEach(x=>{if(meal(x.id))addPlan(x.id,d)})});tab="plan";msg="";save()},
  out:e=>{const d=e.dataset.v;S.out=S.out||{};S.out[d]=OUTN[(OUTN.indexOf(outOf(d))+1)%4];save()},
  srvc:e=>{const p=S.plan[+e.dataset.v];p.servings=p.servings>=8?1:p.servings+1;save()},
  pick:e=>e.parentNode.querySelector("input[type=file]").click(),
  beano:e=>{S.beano[e.dataset.v]=!S.beano[e.dataset.v];save()},
  rmmeal:e=>{const id=e.dataset.v;S.custom=S.custom.filter(m=>m.id!==id);S.plan=S.plan.filter(p=>p.mealId!==id);open=null;save()},
  suggest:()=>suggest(),extract:()=>extract(),
  rm:e=>{S.plan.splice(+e.dataset.v,1);save()},
  srv:e=>{const[i,d]=e.dataset.v.split(":");const p=S.plan[+i];p.servings=Math.max(1,p.servings+ +d);save()},
  cook:e=>{const p=S.plan[+e.dataset.v];p.cooked=true;(meal(p.mealId)?.ing||[]).forEach(i=>{const k=key(i.n);S.inv[k]=Math.max(0,(S.inv[k]||0)-1)});save()},
  store:e=>{store=e.dataset.v;render()},
  tg:e=>{const x=L[+e.dataset.v];if(x.xi!==undefined){S.extra[x.xi].d=!S.extra[x.xi].d;save()}else buy(key(x.n),x.c)},
  addx:()=>{const n=($("#ex").value||"").trim();if(!n)return;S.extra=(S.extra||[]).concat({n,d:false,s:$("#exs").value});save()},
  usual:e=>{S.extra=(S.extra||[]).concat({n:USUALS[+e.dataset.v],d:false,s:"Superstore"});save()},
  clr:()=>{S.extra=S.extra.filter(x=>!x.d);save()},
  pinc:e=>{S.inv[pk()[+e.dataset.v]]++;save()},
  pdec:e=>{S.inv[pk()[+e.dataset.v]]--;save()}
};
const C={
  day:e=>{S.plan[+e.dataset.v].day=e.value;save()},
  mv:e=>{const x=L[+e.dataset.v];if(x.xi!==undefined)S.extra[x.xi].s=e.value;else{S.istore=S.istore||{};S.istore[key(x.n)]=e.value}save()},
  shot:e=>shot(e.dataset.v,e.files[0]),
  dphoto:e=>{draftPhoto=e.files[0]||null}
};
const I={
  pq:e=>{pq=e.value;$("#pg").innerHTML=pgrid()},
  q:e=>{q=e.value;$("#grid").innerHTML=grid()},
  draft:e=>{draft=e.value},
  energy:e=>{S.energy=+e.value;$("#en").textContent=S.energy+"/10";sv()}
};
document.addEventListener("click",ev=>{if(ev.target.closest("select,input,textarea"))return;const el=ev.target.closest("[data-a]");if(el&&A[el.dataset.a])A[el.dataset.a](el)});
document.addEventListener("change",ev=>{const el=ev.target.closest("[data-c]");if(el&&C[el.dataset.c])C[el.dataset.c](el)});
document.addEventListener("input",ev=>{const el=ev.target.closest("[data-i]");if(el&&I[el.dataset.i])I[el.dataset.i](el)});

let drag=null;
function dragClean(){if(!drag)return;clearInterval(drag.iv);drag.g.remove();drag.row.style.opacity="";document.querySelectorAll(".ov").forEach(x=>x.classList.remove("ov"));drag=null}
document.addEventListener("pointerdown",ev=>{const hd=ev.target.closest("[data-drag]");if(!hd)return;ev.preventDefault();const row=hd.closest(".pm"),r=row.getBoundingClientRect(),g=row.cloneNode(true);
  g.style.cssText=`position:fixed;left:${r.left}px;top:${r.top}px;width:${r.width}px;opacity:.9;z-index:50;pointer-events:none;box-shadow:0 8px 24px rgba(0,0,0,.3)`;document.body.appendChild(g);row.style.opacity=".3";
  drag={i:+hd.dataset.drag,g,row,dy:ev.clientY-r.top,y:ev.clientY,tgt:null,iv:setInterval(()=>{if(!drag)return;if(drag.y<90)scrollBy(0,-14);else if(drag.y>innerHeight-120)scrollBy(0,14)},16)}});
document.addEventListener("pointermove",ev=>{if(!drag)return;drag.y=ev.clientY;drag.g.style.top=(ev.clientY-drag.dy)+"px";
  document.querySelectorAll(".ov").forEach(x=>x.classList.remove("ov"));drag.tgt=null;
  const el=document.elementFromPoint(ev.clientX,ev.clientY);if(!el)return;
  const pm=el.closest(".pm[data-pi]");
  if(pm&&+pm.dataset.pi!==drag.i){const b=pm.getBoundingClientRect();drag.tgt={type:"row",idx:+pm.dataset.pi,after:ev.clientY>b.top+b.height/2};pm.classList.add("ov")}
  else{const dy=el.closest(".day[data-day]");if(dy){drag.tgt={type:"day",day:dy.dataset.day};dy.classList.add("ov")}}});
document.addEventListener("pointerup",()=>{if(!drag)return;const{i,tgt}=drag;dragClean();if(!tgt)return;
  const item=S.plan[i],dA=item.day;
  if(tgt.type==="day"){const others=S.plan.map((p,j)=>({p,j})).filter(x=>x.p.day===tgt.day&&x.j!==i);
    if(tgt.day===dA||!others.length){S.plan.splice(i,1);item.day=tgt.day;S.plan.push(item)}
    else{others[0].p.day=dA;item.day=tgt.day}}
  else{const to=S.plan[tgt.idx],dB=to.day;
    if(dB===dA){S.plan.splice(i,1);let at=S.plan.indexOf(to);if(tgt.after)at++;S.plan.splice(at,0,item)}
    else{to.day=dA;item.day=dB}}
  save()});
document.addEventListener("pointercancel",dragClean);
roll();render();
(async()=>{
  try{sample=await claude.use("sample")}catch(e){}
  try{db=await claude.use("db")}catch(e){}
  if(db){ref=db.doc("app/state");
    ref.onSnapshot(s=>{if(s.metadata.hasPendingWrites)return;const d=s.data();if(d)S=Object.assign({plan:[],inv:{},got:{},custom:[],extra:[],istore:{},out:{},energy:5,beano:{}},JSON.parse(JSON.stringify(d)));if(roll())sv();render()},()=>{msg="Sync unavailable.";render()});
    db.collection("weeks").onSnapshot(qs=>{HIST=qs.docs.map(d=>d.data()).filter(x=>x&&x.start).sort((a,b)=>b.start.localeCompare(a.start));render()},()=>{});
    db.collection("photos").onSnapshot(qs=>{qs.docs.forEach(d=>{const x=d.data();if(x&&x.d)P[d.id]=x.d});render()},()=>{})}
  render();
})();
</script></body></html>

````

## Appendix B: Food List (source of truth for shopping)
````
**Food List**
# Produce
- Lettuce
- Cucumber
- Lemon
- Basil
- mini potato
- Bell peppers
# Non-perishable
- Chips 
- dishwasher cleaner
- Honey dijon mustard
- sunflower seeds
# Fridge
- Coffee cream
- Cheese
- Strawberry yogurt
- chicken breast 
- lemon yogurt
# Freezer
# Pharmacy
- Ear Oil
# **Meal Planning**
- quinoa chicken salad (cold meal) 
- Pasta, ground beef meatballs
- mini potatoes, frozen green beans
- roasted carrot side dish
- egg salad sandwich
- Korean bowl - rice and ground chicken 
## **Sat**
## **Sun**
- chicken Salad
## **Mon**
## **Tue**
## **Wed**
## **Thu**
## **Fri**
## **Sat**
## **Sun**
## **Mon**
## **Tue**
# **LATER**
- ~~sparkling water~~
- ~~Snore nasal strips~~
- ~~Razor blade liquid~~
- ~~Ctire - shower caulk~~
- ~~Sherwin Williams paint chip - crushed ice or city loft~~ 
- ~~Gum~~
# Produce
- ~~Kale~~
- ~~Avocado R~~
- ~~Kiwi~~
- ~~Peppers~~
- ~~Grape tomatoes~~
- ~~Lime~~
- ~~carrot~~ 
- ~~Avocado~~ 
- ~~lime~~ 
- ~~chopped salad kit-taylor farms~~
- ~~Peppers~~
- ~~mini Potato~~
- ~~kale~~
- ~~Kiwi~~
- ~~bell pepper~~ 
- ~~Kiwi - golden~~
- ~~Lettuce~~
- ~~blueberries~~
- ~~Bok Choy~~ 
- ~~zucchini~~ 
- ~~Kiwi?~~ 
- ~~blueberries~~
- ~~Raspberries~~ 
- ~~Penne~~
- ~~Toilet paper~~
# ~~Bakery~~
- ~~Wrap~~
- ~~Sliced bread  R maybe~~
- ~~Burger bun~~
- ~~breadcrumbs~~
- ~~Bread~~
- ~~mayo~~
- ~~Baby powder~~
- ~~Ginger paste~~
- ~~Produce~~
# Non-perishable
- ~~Olive oil~~
- ~~Cheetos~~
- ~~balsamic vinegar~~
- ~~rotini pasta~~
- ~~graham cracker~~ 
- ~~Garlic oil~~
- ~~pasta - tubes 😋~~
- ~~Canned corn~~ 
- ~~graham crackers~~
- ~~mayo~~
- ~~alfredo sauce~~ 
- ~~sparkling water~~
- ~~Allergy pills~~
- ~~sidekicks~~
- ~~Crispy onion~~
- ~~Lentils~~
- ~~toothpicks~~
- ~~Gatorade powder~~ 
- ~~sparkling water - longos 2 for $10~~
- ~~Chocolate chips~~
- ~~Distilled water~~
- ~~Maple syrup~~
- ~~Soy sauce~~
- ~~dried cranberries~~
- ~~Ginger paste~~
- ~~Baby powder~~
# ~~Garden~~
- ~~Perlite~~
- ~~Peat moss~~
- ~~Grass seed~~ 
- ~~Potting mix?~~ 
# Fridge
- ~~Ground beef~~
- ~~Coffee cream~~
- ~~Coffee cream~~
- ~~Hummus~~
- ~~big Yogurt  (-$1.25 on checkout)~~ 
- ~~lemon and pineapple/strawberry yogurt (-$1.25 on checkout)~~ 
- ~~Strawberry yogurt~~
- ~~Parmesan cheese~~
- ~~Strawberry yogurt~~
- ~~Sour cream~~
- ~~Coffee cream~~ 
- ~~Big yogurt  (check)~~
- ~~hummus~~
- ~~Eggs~~
- ~~Milk~~
# ~~Beer Store~~
- ~~Beer~~
# Freezer
- ~~Frozen veggies~~
- ~~Frozen spinach~~
- ~~flatbread pizza  R?~~ 
- ~~Quasellia~~
- ~~frozen veg - broccoli, butternut squash~~
- ~~Broccoli~~
- ~~frozen veggies~~
# Pharmacy
- ~~Strong band-aids~~
- ~~face wipes purifying~~
- ~~Mattifying face cream ($12.97 @ Walmart) garnier~~
- ~~Cough syrup~~
- ~~gas-x~~
- ~~Gravol ginger~~ 
- ~~Cuticle cutter~~ 
- ~~Band-Aids~~ 
- ~~Nose spray~~
- ~~Acne bandage~~
- ~~St Ives acne scrub~~
- ~~fries~~
- ~~Ear wax removal kit~~
- ~~Allergy pills~~
- ~~Face soap~~
# ~~Shoppers Drug Mart~~
- ~~eggs - 1.99, limit 2~~
# ~~Walmart~~
# ~~Dollarama~~ 
# ~~Canadian Tire~~
# ~~Garden centre~~
- ~~Sesame oil~~
- ~~Balsamic vinegar~~
- ~~Brown sugar~~
- ~~blueberries~~
- ~~Celebration cookies~~
- ~~milk~~
- ~~Butternut squash~~ 
- ~~vine tomato~~
- ~~Washing machine cleaner~~
- ~~Persian chicken breast & jewelled rice (hellofresh)~~ 
## **Sat**
- ~~chicken & squash w salad bag~~
- ~~Out for dinner (liaan)~~ 
- ~~Chicken salad w/remaining rotisserie chicken~~
- ~~BBQ something~~
- ~~7 spice~~
- ~~Homemade burger (ground chicken) & fries~~
## **Sun**
- ~~Stager~~
- ~~Chicken salad~~ 
## **Mon**
- ~~butternut chicken pasta~~
- ~~Salad with chicken~~
- ~~chicken w broccoli, potatoes~~
- ~~ground beef meatballs with Dijon roasted carrots & peppers, quinoa~~
- ~~chicken salad~~
- ~~taco wrap with ground beef~~
- ~~7 spice~~
- ~~7 spice, ground beef~~
- ~~Ground Chicken Korean bowl~~
- ~~Salad~~
- ~~Baguette BLT with rotisserie chicken~~
- ~~YD wild rice, asparagus, fish~~
- ~~KD dinner? Asparagus chicken~~ 
- ~~Pasta beef or grn chicken~~ 
- ~~teriyaki meal with Bok choy~~
- ~~Squash pasta 🐔 gt cheese~~
- ~~chipotle bowl~~
- ~~chicken quinoa salad 🥗 🍗~~ 
- ~~chicken butternut squash pasta~~ 
- ~~Pasta grn beef~~
- ~~Ground beef Korean meal~~
- ~~Gcheese~~
- ~~Shake n Bake chicken, side kick or wild rice or quinoa or couscous, broccoli~~ 
- ~~Lettuce~~ 
- ~~spinach~~
- ~~canned corn~~
- ~~Honey mustard~~
- ~~Razors~~
- ~~2x Cucumber~~
- ~~Straw/blue/black berries~~
- ~~Grape tomatoes~~
- ~~Apple~~
- ~~potatoes~~
- ~~Gatorade~~ 
- ~~sour cream~~
- ~~ground beef - zehrs~~
- ~~Distilled water~~
- ~~soup~~
- ~~cucumber~~
- ~~bell pepper~~
- ~~lime~~
- ~~Wrap~~
- ~~ginger cookies~~
- ~~salad dressing - kraft~~
- ~~butter~~ 
- ~~Milk~~
- ~~pineapple yogurt~~
- ~~Frozen pizza~~
- ~~Frozen spinach~~
- ~~Eggs~~ 
- ~~pepper~~
- ~~Cucumber~~
- ~~Carrot~~
- ~~bubly sparkling water~~
- ~~hot chocolate~~
- ~~Nasal strips~~
- ~~Nsils~~
- ~~Protein~~ 
- ~~Ground beef~~
- ~~Big yogurt~~
- ~~Hommos~~
- ~~Apple~~
- ~~Lettuce~~
- ~~roasted potato~~
- ~~Cucumber~~
- ~~lemon~~
- ~~Peppers~~
- ~~Pancake mix~~
- ~~cucumber~~
- ~~pear~~
- ~~lime~~
- ~~avocado~~
- ~~grape tomatoes~~
- ~~Gatorade~~ 
- ~~Red onion~~
- ~~bread~~
- ~~Pasta sauce~~
- ~~Khoubz~~
- ~~Ginger Snaps~~
- ~~sour cream~~
- ~~brie~~
- ~~frozen spinach~~
- ~~frozen veg~~
- ~~Ceramic cooktop cleaner~~
- ~~Popcorn~~
- ~~Wood flipper~~
- ~~Frozen veges~~
- ~~Shower oil refill~~
- ~~Hard hat liners~~
- ~~Mason jar~~
- ~~More pizza sauce?~~ 
- ~~pineapple~~
- ~~Fresh basil~~
- ~~Lemon~~
- ~~Kiwi (if cheaper than Costco)~~
- ~~Cucumber~~
- ~~Pumpkin seed? (if cheaper than Costco)~~ 
- ~~Parmesan? - no~~
- ~~bell pepper~~
- ~~White Pasta sauce?~~
- ~~Garlic bread~~
- ~~garlic oil ($8)~~
- ~~Soy sauce (low sodium)~~ 
- ~~Hot Chili Powder (small pack)~~ 
- ~~Ground coriander~~
- ~~Walmart - vanilla powder~~
- ~~Walmart - arugula~~
- ~~Walmart - chicken breast~~  
- ~~measuring cups - Canadian tire~~
- ~~Milk~~
- ~~Lettuce~~
- ~~Bell peppers~~
- ~~Grape tomatoes~~
- ~~Cucumbers -2~~
- ~~sweet chili sauce~~
- ~~Lettuce~~
- ~~2 lime~~
- ~~avocado~~
- ~~mini potato~~
- ~~bread~~
- ~~dried thyme~~
- ~~Lettuce~~
- ~~Cucumber~~ 
- ~~Cherry tomatoes~~
- ~~Peppers~~ 
- ~~Pineapple~~
- ~~sparkling water - bubly~~
- ~~chicken broth~~
- ~~coffee cream~~
- ~~cheese~~
- ~~regular~~
- ~~lettuce - r~~
- ~~avocado - r~~
- ~~cucumbers - pack of 3~~
- ~~lime~~
- ~~2 apples - r~~
- ~~grape tomatoes~~
- ~~bell peppers~~
- ~~potatoes~~
- ~~Smirnoff~~
- ~~sour cream~~
- ~~cucumber~~
- ~~grape tomatoes~~
- ~~Peppers~~
- ~~avocado~~
- ~~lemon~~
- ~~carrots~~
- ~~Spinach~~
- ~~Khobez~~
- ~~sesame seeds~~
- ~~Salsa~~
- ~~sesame seeds~~ 
- ~~coffee cream~~
- ~~protein powder 15% off~~
- ~~eggs~~
- ~~coffee cream~~
- ~~Parmesan cheese~~
- ~~Sour cream~~
- ~~Flat bread pizza~~ 
- ~~frozen strawberries~~
- ~~Bottle lime juice~~
- ~~all-purpose flour~~
- ~~crispy onions~~
- ~~canned lentils - r~~
- ~~buttermilk~~
- ~~lemon & pineapple yogurt - r~~
- ~~cream cheese - r~~
- ~~sour cream - r~~
- ~~frozen butternut squash~~ 
- ~~flatbread pizza - Zehrs~~
- ~~sparkling water - zehrs~~
- ~~two apples~~
- ~~cucumber~~
- ~~Grape tomatoes~~
- ~~AAA lithium batteries~~
- ~~coffee cream~~
- ~~pepperoni~~
- ~~ibuprofen~~
- ~~lettuce (romaine or green leaf)- r~~ 
- ~~blueberries  2.77 x1~~
- ~~lemon x 1~~
- ~~grape tomatoes - r~~
- ~~bell peppers - r~~
- ~~pear- r2 x2~~
- ~~carrots 5lb bag~~ 
- ~~2 Cucumber - r~~
- ~~mini potato - r~~
- ~~mayonnaise - r~~
- ~~sugar snap peas~~
- ~~milk~~
- ~~hummus~~
- ~~big yogurt~~
- ~~cheese~~
- ~~salad dressing - r (pom Zaatar, ginger miso)~~
- ~~feta~~
- ~~hot chocolate~~
- ~~milk~~
- ~~sour cream~~
- ~~lettuce~~
- ~~bell pepper~~
- ~~lime~~
- ~~Avocado~~
- ~~Side k8cks~~
- ~~eggs - r x 12~~
- ~~milk 1l protein~~
- ~~ground beef~~
- ~~Ground Chicken~~ 
- ~~small kombucha~~
- ~~lemon & pineapple yogurt  3x- r~~
- ~~frozen pizza~~
- ~~parmesan cheese~~
- ~~feta - take pic~~
- ~~frozen pizza~~
- ~~Sparking water~~
- ~~red sauce pasta~~
- ~~ginger cookies~~
- ~~Coffee for wifey on way home~~
- ~~Pineapple yogurt~~
- ~~Sobeys pancake mix~~
- ~~blueberries -r~~
- ~~fresh ginger~~
- ~~fresh garlic~~
- ~~parsley~~
- ~~grape tomatoes~~
- ~~zucchini~~
- ~~spinach~~
- ~~cucumber - r~~
- ~~crispy shallots~~
- ~~couscous~~
- ~~red wine vinegar~~
- ~~canned lentils~~
- ~~acetone - dollarama~~
- ~~Beano~~
- ~~zucchini - r~~
- ~~mini potatoes~~ 
- ~~protein milk - r~~
- ~~coffee cream - r~~
- ~~sour cream~~
- ~~ground pork~~
- ~~coffee cream~~
- ~~Butter~~
- ~~apple~~
- ~~grape tomatoes~~
- ~~mayo~~
- ~~Sobeys pancakes~~
- ~~cucumber~~
- ~~Green onion~~ 
- ~~fresh ginger~~
- ~~Pepper~~
- ~~chicken breast~~
- ~~eggs~~
- ~~downy rinse & refresh~~
- ~~big yogurt~~
- ~~Cream~~
- ~~frozen butternut squash~~
- ~~hummus~~
- ~~potato chicken~~
- ~~coffee cream~~
- ~~Kettle~~
- ~~Protein shake~~
- ~~lime~~
- ~~kale~~
- ~~banana~~
- ~~bread~~
- ~~zucchini~~
- ~~feta cheese~~
- ~~coffee cream~~
- ~~carrots~~
- ~~bell peppers~~
- ~~Pineapple~~
- ~~Bell pepper~~
- ~~grape tomatoes~~
- ~~pineapple yogurt~~
- ~~Lemon yogurt~~
- ~~lean ground beef - freshco~~
- ~~chicken breast - food basics check for brand at superstore~~
- ~~butter~~
- ~~milk~~
- ~~gum~~
- ~~wrap~~
- ~~sour cream~~ 
- ~~gum~~
- ~~sparkling water - zehrs~~
- ~~Simplehuman stinky garbage pods~~
- ~~sparkling water - bubly sale~~
- ~~grape tomatoes~~
- ~~lettuce~~
- ~~lemon~~
- ~~Kale~~
- ~~Apple~~
- ~~grape tomatoes~~ 
- ~~zucchini~~
- ~~Small potatoes~~ 
- ~~Salad dressing~~ 
- ~~sparkling water~~ 
- ~~Pasta~~
- ~~allspice~~
- ~~eggs~~
- ~~pineapple yogurt~~
- ~~big yogurt~~
- ~~Frozen veges~~
- ~~deodorant~~
- ~~blueberries~~
- ~~mustard~~
- ~~salsa~~
- ~~deodorant~~
- ~~coffee cream~~ 
- ~~sour cream~~
- ~~sweet chili sauce~~
- ~~apple~~
- ~~Cucumber~~
- ~~Lemon~~
- ~~zucchini~~
- ~~lime~~
- ~~alcoholic drinks 🍻~~
- ~~chicken broth~~
- ~~protein shake~~
- ~~mayonnaise~~
- ~~bread~~
- ~~Gatorade powder~~
- ~~pineapple~~
- ~~Lettuce~~
- ~~lemon~~
- ~~lime~~
- ~~parmesan cheese~~
- ~~bread~~
- ~~maple syrup~~
- ~~lemon ginger tea~~
- ~~Dollar tree?~~ 
- ~~measuring cups~~
- ~~Sobeys Pizza dough frozen - we can make our own dough!!!!~~
- ~~Shake n bake, sidekick, broccoli~~
- ~~Pasta, chicken, Brussel sprout~~
- ~~Chipotle Bowl cubed beef🥑 🍚 🥩 🥗~~ 
- ~~Side kicks~~
- ~~Costumes~~
- ~~sidewalk Chalk~~
- ~~Sat~~
- ~~Salmon,~~ 
- ~~Apple cake~~
- ~~chicken quinoa salad~~ 
- ~~frozen butternut squash~~
- ~~lettuce~~ 
- ~~parsnip~~
- ~~Sobeys - Baguette~~ 
- ~~Sobeys - pizza dough~~ 
- ~~Walmart - boxers~~
# ~~Sat~~
- ~~Pannies~~
- ~~Frozen pizza~~ 
- ~~chipotle bowl gr beef~~ 
- ~~manaeesh lunch, grilled cheese dinner~~
- ~~chipotle bowl~~
- ~~chicken, veggie mix, rice~~
- ~~Chipotle~~ 
# ~~Sat~~
## **Tue**
- ~~udon noodle meal~~
- ~~ground beef chipotle bowl~~
- ~~Butternut squash pasta chicken~~ 
- ~~Butter Chicken~~
- ~~Chipotle~~ 
- ~~Taco + grilled cheese~~
- ~~chicken, frozen veg, sidekicks~~
## **Wed**
- ~~7 spice ground beef~~
- ~~Ground beef pasta~~ 
- ~~udon noodle chicken~~
- ~~something w potatoes, shake n bake, special frozen veggies~~ 
- ~~Chipotle bowl rice chicken~~ 
- ~~Shake n bake Chicken, sidekicks, veggies~~ 
- ~~Chipotle bowl, steak~~
- ~~Sweet Potato, ground beef meal~~ 
- ~~pasta?~~ 
- ~~chicken breast, wild rice & roasted veg (bell pepper & zucchini)~~
- ~~Chicken salad~~
- ~~Pasta grn beef~~
- ~~7 spice, 🐠 for YD~~
- ~~Lunch wrap~~
- ~~Mashed potato, shake n bake, broccoli (cook both chickens for tomorrow)~~ 
- ~~Butter Chicken~~ 
- ~~Chipotle bowl~~
- ~~Small potatoes, broccoli, ground chicken~~
- ~~chicken salad~~ 
- ~~Pasta butternut squash goat cheese chicken~~ 
- ~~YD and KD Lunch egg salad~~ 
- ~~YD pizza dinner~~
- ~~KD Lunch pizza (option)~~
- ~~Yd dinner pizza~~
- ~~KD dinner?~~ 
- ~~? , asparagus, chicken~~
- ~~Ground beef roasted potato  peppers (sweet potato meal-good food)~~
- ~~Korean ground chicken rice bowl~~ 
- ~~BLT baguette?~~
- ~~Grnd beef meat balls, quinoa salad?~~
- ~~7 spice~~ 
- ~~Korean bowl ground 🥩~~ 
- ~~7 spice~~ 
- ~~Beef cube, quinoa, chilli red lentils chick peas~~ 
- ~~chicken sammy w brie pear~~
- ~~Shake n bake chicken wild rice brocc (salmon?)~~ 
- ~~Quesillida~~ 
- ~~7 spice labneh ground chicken (KD out for lunch)~~
- ~~Chicken baguette avocado sammich~~
- ~~chipotle beef with rice~~
- ~~Mashed potato, Shake n bake chicken w roasted carrots~~ 
- ~~?~~ 
- ~~Ground Chicken pasta, zucchini,~~ 
- ~~KD out for lunch, 7 spice for YD~~
- ~~pasta with chicken~~
- ~~egg salad wrap~~
- ~~7 spice ground chicken (3 meals) 🍚~~
- ~~dominos pizza 🍕~~
- ~~Potato, Shak n bake, sautéed peppers (salmon for big Joe)~~ 
## **Thu**
- ~~Chipotle bowl~~
- ~~chicken, sidekicks, salad bag~~
- ~~hellofresh - pork patties with apple & side salad~~
- ~~Kefta wrap~~
- ~~Flatbread pizza~~
- ~~Compost~~
- ~~Garden soil~~
- ~~travel coffee mugs - yeti~~
- ~~shampoo~~
- ~~conditioner~~
- ~~body safe paint~~
- ~~big canvas~~ 
- ~~lunch bag - amazon~~
- ~~Gatorade~~
- ~~mouse trap~~
- ~~Frozen fries~~
- ~~something w tortilla~~
- ~~quesadilla~~
- ~~dinner out - rock orchestra~~ 
- ~~Beef meal potato (KD doesnt eat lunch)~~
- ~~YD first day back~~ 
- ~~Lunch in Chatham, Dinner at home~~ 
- ~~grilled cheese for lunch~~
- ~~dinner out~~
- ~~meatballs with couscous (hf)~~
- ~~grilled cheez 🧀🍞~~
- ~~dinner out burger and fries~~ 
- ~~7 spice (3 meals)~~
- ~~7 spice gr beef frozen veggie~~
- ~~Butter Chicken - frozen veg~~
- ~~Opt 1 - Ground Chicken meatballs, spaghetti squash~~
- ~~Pasta grn beef~~
- ~~?~~ 
- ~~yd out for lunch, potato gr beef for KD~~
- ~~KD out for dinner~~
- ~~Korean gochuchang gr chicken, rice~~
- ~~shake n bake chicken w rice and frozen veggie~~
- ~~shake n bake chicken with Sidekicks~~
- ~~butter chicken - frozen veg~~
- ~~Potato, shake bake n brocc~~
- ~~Chipotle~~ 
- ~~Potato, chicken, veges~~
- ~~Homemade pizza~~ 
- ~~Pasta~~ 
- ~~egg salad wrap~~
- ~~Cold quinoa salad, chicken~~ 
- ~~Quesadilla~~ 
- ~~Q wrap~~
- ~~pesto chicken pasta~~
- ~~Baguette~~ 
- ~~Butternut squash pasta - chicken, goat cheese, pecans, apple~~
- ~~chicken and avocado sandwich~~
- ~~Butter chicken~~ 
- ~~blt sammy~~
- ~~Korean bowl -rice~~
- ~~kefta in a wrap~~
- ~~Egg n toast~~ 
- ~~Taco with ground chicken wrap~~
- ~~Chicken Salad~~
- ~~Korean meal ground chicken, rice~~
- ~~Chicken quesadilla~~ 
- ~~Chipotle bowl, rice, lentils, beans and chicken. maybe mango chicken sausages?~~ 
- ~~roasted carrot with lemon thyme, mashed potatoes~~ 
- ~~Asparagus, Shak n bake, wild rice/side kick rice~~ 
- ~~Chipotle bowl~~
- ~~KD out for lunch~~
- ~~Tire change~~ 
- ~~Grill cheese~~
- ~~BLT baguette~~ 
- ~~Kiki out for lunch~~
- ~~Potato, shake n bake 🐔 W broccoli~~ 
- ~~chicken BLT on baguette~~ 
- ~~Ground Chicken Korean bowl~~
- ~~gr beef pasta w frozen veg~~
- ~~Potato meal ground beef lime bell pepper~~
## **Fri**
- ~~Gcheese~~
- ~~Grilled cheese~~ 
- ~~Gcheese~~
- ~~BLT~~
- ~~Grilled cheese~~
## **Sat**
- ~~Timmie's Chipotle bowl~~
- ~~Grilled jibn~~
## **Sun**
- ~~Chicken salad~~
## **Mon**
- ~~Butternut squash pasta~~ 
## **Tue**
- ~~yd work lunch~~ 
- ~~Butter Chicken~~ 
- ~~Chipotle bowl! Or chicken baguette sammich w avocado~~
- ~~Milestones lunch~~ 
- ~~Pasta ground beef~~ 
- ~~Wild rice or mashed potato  asparagus, shake n bake /salmon~~ 
- ~~7 spice and salmon for Mr muffin~~
- ~~Homemade Ground Chicken burger~~ 
- ~~Homemade pizza~~
- ~~Shak n bake, sidekick pasta and veges~~ 
- ~~Chicken?~~ 
- ~~Chicken wrap? With taco spice like fajitas~~
- ~~fish/sausage w asparagus, rice~~
- ~~Pasta with chicken sausages (or spaghetti squash)~~ 
- ~~Butter Chicken~~ 
- ~~sidekick, zucchini, shake n bake chicken~~ 
- ~~chicken salad 🐔~~ 
- ~~Ground Chicken pasta~~ 
- ~~Grnd beef pasta~~
- ~~Greek meatballs w sidekicks pasta  w frozen veges~~
- ~~7 spice ground 🥩~~ 
- ~~butter chicken 🍚 🍗~~ 
- ~~Bbq Potato, mix veg & kafta~~
- ~~Chicken salad~~ 
- ~~potato, gr beef, tomato, sour cream~~
- ~~Couscous tahini ground beef meatballs~~ 
- ~~ground beef pasta~~
- ~~Ground beef or ground pork, potato~~ 
- ~~?~~ 
- ~~ground beef sweet potato (with small potatoes instead)~~
- ~~salad with chicken~~
- ~~7 spice~~
- ~~Salad~~
- ~~Chicken salad~~
- ~~lettuce bun burger - lunch~~
- ~~Rotisserie chicken salad with halloumi~~
- ~~Wild rice, Chicken salad~~ 
- ~~Chipotle Bowl W side kick rice~~ 
- ~~chicken salad 🥗 🍗~~
- ~~Chorizo (gr chicken) pineapple rice 🍚 🍗~~ 
- ~~Homemade pizza (ya right)~~
- ~~Chicken salad~~
- ~~BLT lunch~~
- ~~chicken salad~~
- ~~Chicken salad~~
- ~~Chicken salad chicken~~
- ~~Peameal bacon~~ 
- ~~Chicken, pear sammich~~
- ~~Pepperoni pizza~~
- ~~Chicken salad~~
- ~~Chicken salad~~ 
- ~~Egg + toast~~
- ~~Grill cheese~~
- ~~chicken salad 🥗~~ 
- ~~Salad pemeal~~
- ~~chicken salad with rice~~ 
- ~~Chipotle bowl ground beef~~
- ~~Pancake, pizza, salad~~
- ~~Wedges, meatballs, salad~~ 
- ~~salad~~
- ~~salad~~
- ~~Salad~~
- ~~Homemade burger~~ 
- ~~Butter Chicken with rice~~
- ~~Homemade burger use burger buns~~
- ~~Grilled cheese~~
- ~~Homemade burgers and fries~~
- ~~Gcheese~~
- ~~chipotle bowl w rice chicken~~
- ~~Burger~~
- ~~Pasta meat ballz + baguette~~
- ~~Lemon~~
- ~~lemon yogurt~~
- ~~whole wheat flour~~
- ~~Hot chilli sauce no sugar~~ 
- ~~whipped cream cheese~~
- ~~shake n bake~~
- ~~chicken broth~~
- ~~steel wool for kettle~~
- ~~USB cord~~
- ~~condenser coil cleaner~~
- ~~Frying pan/saucepan coupon deal~~ 
- ~~night light~~
- ~~deep heat~~
````

## Appendix C: Meal Planning spreadsheet export (may be truncated in places)
````
## Sheet: Fucked
Day
46004	kiki	joe
Breakfast	FALSE
Lunch	FALSE
Dinner
46005
Breakfast
Lunch
Dinner	Salad; Chicken thighs/breast	Salad; Chicken thighs/breast
46006
Breakfast
Lunch	Salad; Chicken thighs/breast	Salad; Chicken thighs/breast
Dinner	Rice; Ground beef with 7 spices	Rice; Ground beef with 7 spices
46007
Breakfast
Lunch	2. KD Eating out	Rice; Ground beef with 7 spices
Dinner	Pasta, Goat cheese, chicken	Pasta, Goat cheese, chicken
46008
Breakfast
Lunch	Pasta, Goat cheese, chicken	Pasta, Goat cheese, chicken
Dinner	Sweet Potato; spiced ground beef, salsa and lime	Sweet Potato; spiced ground beef, salsa and lime
46009
Breakfast
Lunch	Sweet Potato; spiced ground beef, salsa and lime	3.YD Eating out
Dinner	2. KD Eating out	Sweet Potato; spiced ground beef, salsa and lime
46010
Breakfast	FALSE	FALSE
breakfast	FALSE	FALSE
lunch	Grilled Cheese🧀🥪	FALSE	Grilled Cheese🧀🥪	FALSE
Dinner	4. KD and YD eating out	FALSE	4. KD and YD eating out	FALSE
46011
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
46012
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
... (truncated at 1000 rows)
## Sheet: Week Plan
Day	kiki	joe
45843	1.NONE	1	Chipotle Bowl with lentils 	4.0
Breakfast	FALSE	FALSE	Shake n Bake pork, salad	Chipotle Bowl with lentils 	4	Pasta, Goat cheese, chicken	4.0
Lunch	FALSE	FALSE	Pasta, Goat cheese, chicken	Eggs; salad	2	Quinoa salad, chicken	4.0
Dinner	FALSE	FALSE	Quinoa salad, chicken	Pasta, Goat cheese, chicken	4	Shake n Bake pork, salad	4.0
45844	Chipotle Bowl with lentils 	Quinoa salad, chicken	4	Eggs; salad	2.0
Breakfast	FALSE	FALSE	Salmon; Wild Rice, veges 🐠 	Salmon; Wild Rice, veges 🐠 	2	Salmon; Wild Rice, veges 🐠 	2.0
Lunch	FALSE	FALSE	Eggs; salad	Shake n Bake pork, salad	4	1.NONE	1.0
Dinner	Shake n Bake pork, salad	FALSE	Shake n Bake pork, salad	FALSE	1.NONE	0	0.0
45845	0	0.0
Lunch	Shake n Bake pork, salad	FALSE	Shake n Bake pork, salad	FALSE	0	0.0
Dinner	Pasta, Goat cheese, chicken	FALSE	Pasta, Goat cheese, chicken	FALSE	0	0.0
45846	0	0.0
Lunch	Pasta, Goat cheese, chicken	FALSE	Pasta, Goat cheese, chicken	FALSE	0	0.0
Dinner	Quinoa salad, chicken	FALSE	Quinoa salad, chicken	FALSE
45847
Breakfast	FALSE	FALSE
Lunch	Quinoa salad, chicken	FALSE	Quinoa salad, chicken	FALSE
Dinner	Chipotle Bowl with lentils 	FALSE	Chipotle Bowl with lentils 	FALSE
45848
Breakfast	FALSE	FALSE
Lunch	Chipotle Bowl with lentils 	FALSE	Chipotle Bowl with lentils 	FALSE
Dinner	Salmon; Wild Rice, veges 🐠 	FALSE	Salmon; Wild Rice, veges 🐠 	FALSE
45849
Breakfast	FALSE	FALSE
breakfast	FALSE	FALSE
lunch	Eggs; salad	FALSE	Eggs; salad	FALSE
Dinner	1.NONE	FALSE	FALSE
45850
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
45851
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
... (truncated at 1000 rows)
## Sheet: Meals
Meals	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
1.NONE	Pick a carb	Pick a protein	Pick a vege
2. KD Eating out	white sliced bread	Ground beef	Zucchini
3.YD Eating out	Baked potato	Ground chicken	Asparagus
4. KD and YD eating out	Small potatoes	Ground turkey 	Carrots
🤷🏽‍♂️
Beans; Chilli, veges, diced tomato (vegetarian meal) 	Beans
BLT (pork)  🥓 	Bacon	Mayonnaise	Lettuce	Tomato	Whole wheat bread	Chicken breast	Medley of veges
Bowl; Thai style, rice, pork, pepperz zucchini	Ground pork	Bell peppers	Zucchini	Sesame seed	Teriyaki sauce 	Chilli flakes 	White rice	Chicken thighs	Parsnips
Breakfast; eggs, hashbrown, peppers, guac, goatcheese	Avocado	Lime	Hash brown	Goat cheese 	Bell peppers	Cucumber	Cherry tomato	Brown rice 	Pork steak	Green peppers
Breakfast; egg wrap 🥚 🌯
Burger; Breaded Chicken (costco) and fries	Burger bun	Breaded chicker burger	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Fries	Wild rice 	Beef steak	Green onions
Burger; Breaded Chicken (costco) and salad	Burger bun	Breaded Chicken Burger	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Brown pasta	Salmon	Block choy
Burger; homemade ground chicken and fries	Burger bun	Ground chicken	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Fries	egg	White pasta 	Bacon
Burger; homemade ground chicken and salad	Burger bun	Ground chicken	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	egg	Udon noodles	Pepperoni
Burger; homemade ground turkey and fries	Burger bun	Ground turkey	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Fries	egg	Carbless meal
Burger; homemade ground turkey and salad	Burger bun	Ground turkey	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	egg	Wrap
Burger; homemade ground beef and fries	Burger bun	Ground Beef	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Fries	egg
Burger; homemade ground beef and salad	Burger bun	Ground Beef	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	egg
Burger, frozen beef and fries 	Burger bun	Froze Beef Burger	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Fries
Burger, frozen beef and salad 	Burger bun	Froze Beef Burger	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber
Burger; vege burger and fries	Burger bun	Vege Burger	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Fries
Burger; vege burger and salad	Burger bun	Vege Burger	Cheese	Tomato	Lettuce	Mayonnaise	Pickle	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber
Butter Chicken; rice, peppers, zucchini	Butter chicken sauce	Bell peppers	Zuchinni	rice	Chicken	Pancakes
Butternut Squash; chicken, zucchini, bell pepper	Pizza
Carrots with tahini, pork (meal lime)
Chipotle Bowl; Rice, chicken thighs, beans
Chipotle Bowl; Rice, Pork loin, beans, veges
Chipotle Bowl; Rice, cubed beef, beans 🫘🥗
Chipotle Bowl; Rice, ground beef, beans 🫘🥗
Chipotle WRAP; wrap, ground beef, beans 🫘🥗
Deli; wrap
Eggs; salad
Fairlife
Grilled Cheese🧀🥪	Bread	Butter	Cheese
Lentils and Rice
Pancakes; Frozen cottage cheese and yogurt	Cottage Cheese	Greek Yogurt	Egg Whites	Cinnamon	Baking powder	Whole wheat flour	chia seeds	whipped cream	maple syrup
Pancakes; Kodiak
Pancakes; Waffles
Pasta; Chicken, red basil sauce
Pasta; Chicken, rosee sauce
Pasta; Pork, rosee sauce	Pork	pasta	Red pasta sauce	Alfredo sauce	Bell peppers	Zucchini	Italiano seasoning	Salt
Pasta; chicken, white sauce
Pasta; chicken, white sauce, peas, feta (goodfood)
Pasta; Ground beef
Pasta; meatballs beef & homemade tomato sauce
Pasta; Pork sausage, veges
Pasta; meatballs beef
Pasta; Udon noodles, ground beef, ginger, teriyaki, peppers
Pasta; 🍝Udon noodles, bbq chicken, ginger, teriyaki, peppers	Beef patties
Pasta, Goat cheese, chicken
Pasta; Cottage Cheese
Pizza, Panago
Pizza, flatbread
Potato; Basil pesto chicken and Zucchini
Potato; Chicken thighs/breast, broccoli	Potato	Chicken	Broccoli	Parmesan cheese
Potato; Chicken thighs/breast, zucchini, carrots, parsnips
Potato: Mashed, shake n bake chicken with veges
Potato; Creamy mustard, chicken breast (goodfood)
Potato; Pork and broccoli/peppers
Potato; mashed, chicken thigh, string beans (goodfoodl
Potato; mashed, pork, veges
Potato; baby, shake n bake pork with veges
Potato; Baby roasted, beef steak, corn, bell peppers	Potato	Chicken	Broccoli	Parmesan cheese
Quesadilla, Chicken breast and cheese
Quinoa; zucchini, halloumi, peppers, chicken (goodfood)
Quinoa: Chicken shake n bake with veges
Quinoa; chickpeas, carrots, cumin yogurt (vegetarian) 	Quinoa 	Cumin	Greek yogurt	Chick peas	Carrots	Lime	Broth	Parsley 	Black pepper 	Chilli powder 	Garlic
quinoa or couscous; beef meatballs with veggies
Rice; Beans chilli (goodfood) 	Rice
Rice; Chicken thigh, garlic rice, string beans (goodfood) 	Rice
Rice; Chicken thighs/breast, broccoli	Rice
Rice; Chicken thighs/breast, zucchini, carrots, parsnips	Rice
Rice; Wild, Chicken thighs/breast, asparagus	Rice
Rice; butter chicken
Rice; Ground beef, zucchini, ginger, snap peas, bell pepper	Rice
Rice; Ground Beef, cucumber, ginger, green onion 	Rice
Rice; cubed beef with veggies
Rice; Pork and zucchini/peppers (sumac & mint)	Rice
Rice; Thai style, lemongrass, chicken thighs (goodfood) 	Rice
Rice; Thai style, teriyaki sauce, pork	Rice	Pork	Teriyaki sauce	Sesame seed	Corn	Bell peppers	Sweet chilli sauce 	Hot chilli flakes 	Ginger
Rice; kousa with ground beef	Rice
Rice; Ground beef with 7 spices, stuffed peppers 🫑
Rice; Ground beef with 7 spices	Rice	Ground beef	7 spices	Cucumber	Salt
Rice; Pork carrot slaw
Salad, peameal bacon and rice	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Pemeal Bacon	Rice
Salad; black bean, quinoa, tabbouleh	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Black bean	Quinoa	Parsley	Tomatoe
Salad; 🥒 🍅 Quinoa, Rotiserrie chicken 🐔
Salad; Chicken thighs/breast	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Chicken
Salad: Rotiserrie chicken	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Rotisserie Chicken
Salad; pork	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Pork
Salad; Cubed beef	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Cubed Beef
Salad; Halloumi, peach, egg	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Halloumie	Peach	Egg
Salad; Kafta (beef) 	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Kafta beef
Salad; rice, egg	Lettuce	Grape Tomatoes	Radish	Bell Peppers	Carrots	Salad Dressing	Cucumber	Pecan	Goat Cheese	Seeds	Egg	Rice
Salad; rice, chicken
Salad; Chicken, Pasta, 🍅, 🥒, feta with pom zaatar
Salmon; Wild Rice, veges 🐠 	Wild Rice	Salmon	Bell Pepper	Asparagus	Grape Tomato
Sandwich; Bacon, eggs (pork) 	Sandwich bread	bacon	Egg	Mayonnaise	lettuce	tomatoe
Sandwich; chicken, bacon, avo	Sandwich bread	bacon	Chicken	Mayonnaise	lettuce	tomatoe	Sandwich sauce
Sausage, pork with bun
Shake n Bake; Chicken breast, Rice, Zucchini	Chicken	Shake n Bake	Rice	Zucchini
Shepperd's pie; ground beef, mashed potatoes 	Chicken	Shake n Bake	Rice	Zucchini
Spaghetti Squash; Chicken, marina sauce, cheese
Spaghetti Squash; Ground beef, marina sauce, cheese
Sweet Potato; spiced ground beef, salsa and lime
Taco; Ground beef
Taco; Ground chicken
Taco; Ground Turkey
Toast; Egg
Wrap; Kafta, hommos
Wrap; egg	Wraps	Egg	Mayonnaise	Salt	Pepper	Lettuce
Wrap; Chicken and veges
Wrap; pork and hummus
Wrap; Rotiserrie chicken
Yogurt with chia & granola
## Sheet: Ingredients
## Sheet: Template new
Day	Meals kd	Meals yd
45374
Breakfast	1.NONE	FALSE	1.NONE	FALSE
Lunch	1.NONE	FALSE	1.NONE	FALSE
Dinner	1.NONE	FALSE	1.NONE	FALSE
45375
Breakfast	FALSE	FALSE
Lunch	1.NONE	FALSE	1.NONE	FALSE
Dinner	FALSE	FALSE
45376
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
45377
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
45378
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
45379
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
45380
Breakfast	FALSE	FALSE
breakfast	FALSE	FALSE
lunch	FALSE	FALSE
Dinner	FALSE	FALSE
45381
Breakfast	FALSE	FALSE
Lunch	1.NONE	FALSE	1.NONE	FALSE
Dinner	FALSE	FALSE
45382
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
... (truncated at 1000 rows)
## Sheet: Apr 13
Day	Meals	Comments
45395
Breakfast
Lunch	Rice; Ground beef with 7 spices
Dinner	BLT	<goat cheese
45396
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese	<goat cheese
Lunch	Grill cheese
Dinner	Salad; pork
45397
Breakfast	1.NONE
Lunch	Rice; Ground beef with 7 spices
Dinner	Salad; pork	Salmon; Wild Rice, veges
45398
Breakfast	1.NONE
Lunch	Chicken, wild rice, asparagus 	YD woodstock
Dinner	Salad; pork	Salad; pork
45399
Breakfast	1.NONE
Lunch	KD proposal 🤢	Chicken, wild rice, asparagus
Dinner	Pasta; Ground beef
45400
Breakfast	1.NONE
Lunch	Pasta; Ground beef
Dinner	Chipotle Bowl; Rice, chicken thighs, beans
45401
Breakfast	1.NONE
breakfast
lunch	Chipotle Bowl; Rice, chicken thighs, beans
Dinner
45402
Breakfast
Lunch
Dinner
45403
Breakfast
Lunch
Dinner
## Sheet: EMPTY TEMPLATE
Day	Meals	Comments
45346
Breakfast
Lunch
Dinner
45347
Breakfast
Lunch
Dinner
45348
Breakfast	1.NONE
Lunch
Dinner
45349
Breakfast	1.NONE
Lunch
Dinner
45350
Breakfast	1.NONE
Lunch
Dinner
45351
Breakfast	1.NONE
Lunch
Dinner
45352
Breakfast	1.NONE
breakfast
lunch
Dinner
45353
Breakfast
Lunch
Dinner
45354
Breakfast
Lunch
Dinner
## Sheet: Apr 6
Day	Meals	Comments
45388
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	ice cream
Dinner	Burger; homemade ground beef and fries
45389
Breakfast	Pancakes; Kodiak
Lunch	orange chicken w couscous
Dinner	Salad; pork	halloumi, 3 meals
45390
Breakfast	1.NONE
Lunch	Salad; pork	KD eating lunch out
Dinner	Potato; Chicken thighs/breast, broccoli
45391
Breakfast	1.NONE
Lunch	Potato; Chicken thighs/breast, broccoli
Dinner	Rice; cubed beef with veggies
45392
Breakfast	1.NONE
Lunch	Rice; cubed beef with veggies
Dinner	Pasta; chicken, white sauce
45393
Breakfast	1.NONE
Lunch	Pasta; chicken, white sauce
Dinner	Rice; Ground beef with 7 spices
45394
Breakfast	1.NONE
breakfast
lunch	Rice; Ground beef with 7 spices
Dinner
45395
Breakfast
Lunch
Dinner
45396
Breakfast
Lunch
Dinner
## Sheet: Mar 30
Day	Meals	Comments
45381
Breakfast	Notes:
Lunch	1. Need to use lots of lettuces
Dinner	Asparagus meal? 	2. Fresh broccoli
45382	Chipotle bowl	3. Asparagus
Breakfast	Pancakes; Kodiak	Salad
Lunch
Dinner	#2 - chicken stir fry + asparagus	#1
45383
Breakfast	1.NONE
Lunch	#2 - chicken stir fry + asparagus
Dinner	pork with veg #1 (3 meals)	#2	<can be teriyaki meal, + asparagus
45384
Breakfast	1.NONE
Lunch	pork for KD (YD out)	YD out
Dinner	Chipotle Bowl; Rice, cubed beef, beans	0.0
45385
Breakfast	1.NONE
Lunch	Chipotle Bowl; Rice, cubed beef, beans
Dinner	#4 - chicken with mashed potatoes	#4	< we have these ingredients - can be mashed potato	Ok
45386
Breakfast	1.NONE
Lunch	#4 - chicken with potatoes
Dinner	#5 - orange chicken couscous	#5	< we have these ingredients
45387
Breakfast	1.NONE
breakfast
lunch	#5 - orange chicken couscous
Dinner	Salad; Halloumi, peach, egg
45388
Breakfast
Lunch	Salad; Halloumi, peach, egg
Dinner
45389
Breakfast
Lunch
Dinner
## Sheet: March 16
Day	Meals	SHUFFLED	Comments
45367	45367
Breakfast
Lunch
Dinner	Pasta; Ground beef 	DINNER	Pasta; Ground beef
45368	45368
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	Icecream
Dinner	Salad; Cubed beef	DINNER	salad, cubed beef
45369	45369
Breakfast	1.NONE	1.NONE
Lunch	Salad; Cubed beef	LUNCH	Pasta; Ground beef
Dinner	Vermicelli rice, shish tawook chicken, brocc	DINNER	salad, cubed beef
45370	45370.0
Breakfast	1.NONE	1.NONE
Lunch	Vermicelli rice, shish tawook chicken, brocc	LUNCH	Blt
Dinner	Butternut squash, pork, roasted veges	DINNER	Vermicelli rice, shish tawook chicken, brocc
45371	45371	KD OUT FOR LUNCH
Breakfast	1.NONE	1.NONE
Lunch	Butternut squash, pork, roasted veges	LUNCH	Vermicelli rice, shish tawook chicken, brocc
Dinner	Chipotle Bowl; Rice, chicken thighs, beans	DINNER	Butternut squash, pork, roasted veges	3 meals
45372	45372
Breakfast	1.NONE	1.NONE
Lunch	Chipotle Bowl; Rice, chicken thighs, beans	LUNCH	Butternut squash, pork, roasted veges
Dinner	Salad; Cubed beef	DINNER	Chipotle bowl
45373	45373
Breakfast	1.NONE	1.NONE
breakfast
lunch	Salad; Cubed beef	LUNCH	Chipotle bowl
Dinner	1.NONE	DINNER	salad, cubed beef
... (truncated at 1000 rows)
## Sheet: Mar 23
Day	Meals kd	Meals yd
45374
Breakfast	Egg sammich	TRUE	Egg sammich	TRUE
Lunch	Salad; Chicken thighs/breast	TRUE	Salad; Chicken thighs/breast	TRUE
Dinner	Untoasted bagel	TRUE	Salmon; Wild Rice, veges	TRUE
45375
Breakfast	Pancakes; Frozen cottage cheese and yogurt	TRUE	Pancakes; Frozen cottage cheese and yogurt	TRUE
Lunch	TRUE	TRUE
Dinner	Pizza homemade	TRUE	Pizza homemade	TRUE
45376
Breakfast	1.NONE	FALSE	1.NONE	FALSE
Lunch	Pizza homemade	TRUE	YD out	TRUE
Dinner	Sweet Potato; spiced ground beef, salsa and lime	TRUE	Pizza homemade	TRUE
45377
Breakfast	1.NONE	FALSE	1.NONE	FALSE
Lunch	Sweet Potato; spiced ground beef, salsa and lime	TRUE	YD out	TRUE
Dinner	Butter Chicken; rice, peppers, zucchini	TRUE	Sweet Potato; spiced ground beef, salsa and lime	TRUE
45378
Breakfast	1.NONE	FALSE	1.NONE	FALSE
Lunch	Butter Chicken; rice, peppers, zucchini	TRUE	Sweet Potato; spiced ground beef, salsa and lime	TRUE
Dinner	Salad; Chicken thighs/breast	TRUE	Salad; Chicken thighs/breast	TRUE
45379
Breakfast	1.NONE	FALSE	1.NONE	FALSE
Lunch	Butter Chicken; rice, peppers, zucchini	FALSE	Butter Chicken; rice, peppers, zucchini	FALSE
Dinner	Pasta; meatballs	FALSE	Pasta; meatballs	FALSE
45380
Breakfast	1.NONE	FALSE	1.NONE	FALSE
breakfast	FALSE	FALSE
lunch	Salad; Chicken thighs/breast	FALSE	Salad; Chicken thighs/breast	FALSE
Dinner	Pasta; meatballs	FALSE	Pasta; meatballs	FALSE
45381
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	1.NONE	FALSE	1.NONE	FALSE
45382
Breakfast	FALSE	FALSE
Lunch	FALSE	FALSE
Dinner	FALSE	FALSE
## Sheet: Mar 9
Day	Meals	Comments
45360
Breakfast	Toast; Egg
Lunch
Dinner	Chipotle Bowl; Rice, cubed beef, beans
45361
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	Chipotle Bowl; Rice, cubed beef, beans
Dinner	Salad; Chicken thighs/breast
45362
Breakfast	1.NONE
Lunch	Salad; Chicken thighs/breast
Dinner	Spaghetti Squash, grnd beef meatballs, frozen peas
45363
Breakfast	1.NONE
Lunch	Spaghetti Squash, grnd beef meatballs, frozen peas
Dinner	Wild rice, shake n bake pork, broccoli
45364
Breakfast	1.NONE
Lunch	Wild rice, shake n bake pork, broccoli
Dinner	Sandwich; chicken and bacon
45365
Breakfast	1.NONE
Lunch	Sandwich; chicken and bacon
Dinner	Lentils and Rice
45366
Breakfast	1.NONE
breakfast
lunch	Lentils and Rice
Dinner	Quesadilla, Chicken breast and cheese	or flatbread pizza
45367
Breakfast
Lunch	Quesadilla, Chicken breast and cheese
Dinner
45368
Breakfast
Lunch
Dinner
## Sheet: Mar 2 week
Day	Meals	Comments
45353
Breakfast	1.NONE
Lunch	Butter Chicken; rice, peppers, zucchini
Dinner	Salad; Cubed beef
45354
Breakfast	Pancakes; Kodiak
Lunch	Salad; Cubed beef
Dinner	Rice, teriyaki style w chicken, asparagus
45355
Breakfast	1.NONE
Lunch	Rice, teriyaki style w chicken, asparagus
Dinner	Potato; Pork and broccoli/peppers
45356
Breakfast	1.NONE
Lunch	Potato; Pork and broccoli/peppers
Dinner	Sandwich; chicken and bacon
45357
Breakfast	1.NONE
Lunch	Sandwich; chicken and bacon
Dinner	Rice; Ground beef with 7 spices
45358
Breakfast	1.NONE
Lunch	Rice; Ground beef with 7 spices
Dinner	Spaghetti Squash; Chicken, marina sauce, cheese
45359
Breakfast	1.NONE
breakfast
lunch	Spaghetti Squash; Chicken, marina sauce, cheese
Dinner	BLT
45360	Toronto for Emma's bday
Breakfast
Lunch	4. KD and YD eating out
Dinner	4. KD and YD eating out
45361	amirabear bday 🌈
Breakfast
Lunch
Dinner
## Sheet: Feb 24 week
Day	Meals	Comments
45346
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	Bagel cream cheese snack
Dinner	Chipotle Bowl; Rice, cubed beef, beans
45347
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	Pizza, flatbread
Dinner	Salmon; Wild Rice, veges	KD??
45348
Breakfast	1.NONE
Lunch	Pizza, flatbread
Dinner	Salad; Chicken thighs/breast
45349	KD @ school
Breakfast	1.NONE
Lunch	Salad; Chicken thighs/breast
Dinner
45350
Breakfast	1.NONE
Lunch	brown rice, pork & broccoli
Dinner	YD eating out; 3 meals
45351
Breakfast	1.NONE
Lunch	brown rice, pork & broccoli
Dinner
45352
Breakfast	1.NONE
breakfast
lunch	BLT
Dinner	Butter Chicken; rice, peppers, zucchini
45353
Breakfast
Lunch	Butter Chicken; rice, peppers, zucchini
Dinner
45354
Breakfast
Lunch
Dinner
## Sheet: Feb 17 week
Day	Meals	Comments
45339
Breakfast	1.NONE
Lunch	Score pizza 🍕
Dinner	Salad; Chicken thighs/breast
45340
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	Salad; Chicken thighs/breast
Dinner	Lentils and Rice
45341
Breakfast	1.NONE
Lunch	pork salad
Dinner	Salmon; Wild Rice, veges	Wild rice, asparagus, chicken burger
45342
Breakfast	1.NONE
Lunch	3.YD Eating out	Grilled cheess
Dinner	Pasta; Ground beef
45343
Breakfast	1.NONE
Lunch	Lentils and Rice
Dinner	Quinoa: Chicken shake n bake with veges
45344
Breakfast	1.NONE
Lunch	Pasta; Ground beef
Dinner	Chipotle Bowl; Rice, chicken thighs, beans
45345
Breakfast	1.NONE
breakfast
lunch	Quinoa: Chicken shake n bake with veges
Dinner	Chipotle Bowl; Rice, chicken thighs, beans
45346
Breakfast
Lunch
Dinner
45347
Breakfast
Lunch
Dinner
## Sheet: Feb 10 week
Day	Meals	Comments
45332
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	CHIPOTLE! (Toronto)
Dinner
45333
Breakfast	Pancakes; Kodiak
Lunch	Burger; homemade ground beef and salad	With avocado
Dinner	BLT
45334
Breakfast	1.NONE
Lunch	2. KD Eating out	BLT for YD
Dinner	Salad; Halloumi, peach, egg	<With avocado
45335	KD at school
Breakfast	1.NONE
Lunch	Salad; Halloumi, peach, egg
Dinner	Potato: Mashed, shake n bake chicken with veges	<roast potato and broccoli
45336	KD at school
Breakfast	1.NONE
Lunch	Potato: Mashed, shake n bake chicken with veges
Dinner	ground turkey 7 spices with rice
45337
Breakfast	1.NONE
Lunch	ground turkey 7 spices with rice
Dinner	Sweet Potato; spiced ground beef, salsa and lime
45338
Breakfast	1.NONE
breakfast
lunch	Sweet Potato; spiced ground beef, salsa and lime
Dinner	Butter Chicken; rice, peppers, zucchini	Reality?  yea
45339
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	Butter Chicken; rice, peppers, zucchini
Dinner	<Adventure challenge with meal
45340
Breakfast
Lunch
Dinner
## Sheet: Feb 4 week
Day	Meals	Comments
45325
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch
Dinner	ground beef mashed potato (goodfood)
45326
Breakfast
Lunch	ground beef mashed potato (goodfood)
Dinner	Salad: Rotiserrie chicken
45327
Breakfast	1.NONE
Lunch	Salad: Rotiserrie chicken
Dinner	rice, ground turkey with 7 spices
45328
Breakfast	1.NONE
Lunch	rice, ground turkey with 7 spices
Dinner	Sandwich; chicken and bacon
45329
Breakfast	1.NONE
Lunch	YD out for lunch (Woodstock)	KD grilled cheez
Dinner	Pasta; chicken, white sauce, peas, feta (goodfood)
45330
Breakfast	1.NONE
Lunch	Pasta; chicken, white sauce, peas, feta (goodfood)
Dinner	Rice; Thai style, teriyaki sauce, pork
45331
Breakfast	1.NONE
breakfast
lunch	Rice; Thai style, teriyaki sauce, pork
Dinner	Burger; Breaded Chicken (costco) and fries	homemade chicken burger
45332
Breakfast
Lunch	CHIPOTLE! (Toronto)
Dinner
45333
Breakfast
Lunch
Dinner
## Sheet: Jan 27 week
Day	Meals	Comments
45318
Breakfast	Pancakes; Kodiak
Lunch	Grilled cheese
Dinner	pizza 🍕
45319
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	pizza 🍕
Dinner	Salad; Chicken thighs/breast
45320
Breakfast	1.NONE
Lunch	Salad; Chicken thighs/breast
Dinner	Potato; Pork and broccoli/peppers
45321
Breakfast	1.NONE
Lunch	3.YD Eating out	Potato; Pork and broccoli/peppers
Dinner	tandoori chicken breast with rice
45322
Breakfast	1.NONE
Lunch	tandoori chicken breast with rice	YD eating out
Dinner	ground pork with bulgur
45323
Breakfast	1.NONE
Lunch	ground pork with bulgur
Dinner	chicken thigh with quinoa
45324
Breakfast	1.NONE
breakfast
lunch	chicken thigh with quinoa
Dinner	ground beef meatloaf w mashed potato 	only do 1/2 potatoes
45325
Breakfast
Lunch	ground beef meatloaf w mashed potato 	make fresh mashed potato
Dinner	YD has one leftover meal KD to find something else 😂
45326
Breakfast
Lunch
Dinner
## Sheet: Jan 20 week
Day	Meals	Comments
45311
Breakfast
Lunch	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Dinner	grilled cheese
45312
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch
Dinner	Chipotle Bowl; Rice, chicken thighs, beans	ground beef
45313
Breakfast	1.NONE
Lunch	Chipotle Bowl; Rice, chicken thighs, beans
Dinner	Potato; Pork and broccoli/peppers	carrots
45314
Breakfast	1.NONE
Lunch	Potato; Pork and broccoli/peppers
Dinner	3.YD Eating out	Kiki cooks for 4 - gr beef 7 spice
45315
Breakfast	1.NONE
Lunch	Rice; Ground beef with 7 spices
Dinner	Sandwich; chicken and bacon	sliced bread
45316
Breakfast	1.NONE
Lunch	2. KD Eating out	YD 4th meal from Tues (gr beef)
Dinner	Salad; Chicken thighs/breast
45317
Breakfast	1.NONE
breakfast
lunch	Sandwich; chicken and bacon
Dinner	Salad; Chicken thighs/breast
45318
Breakfast	Pancakes; Kodiak
Lunch
Dinner
45319
Breakfast
Lunch
Dinner
## Sheet: Jan 15 week
Day	Meals	Comments
45305	Week Shopping List:	<Starts at dinner Sunday	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast
Lunch
Dinner	Beans; Chilli, veges, diced tomato (vegetarian meal)
45306
Breakfast
Lunch	BLT
Dinner	pizza
45307
Breakfast	1.NONE
Lunch	Pizza, flatbread
Dinner	Bowl; Thai style, rice, pork, pepperz zucchini	< chicken
45308
Breakfast	1.NONE
Lunch	Beans; Chilli, veges, diced tomato (vegetarian meal)
Dinner	Bowl; Thai style, rice, pork, pepperz zucchini	Cut veges for salad
45309
Breakfast	1.NONE
Lunch	Salad; Halloumi, peach, egg
Dinner	Pasta; meatballs	< ground beef or turkey
45310
Breakfast	1.NONE
Lunch	Pasta; meatballs	< ground beef or turkey
Dinner	Salad; Halloumi, peach, egg
45311
Breakfast	1.NONE
breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese	GUAC AND GOAT CHEEZ
lunch	Potato; Chicken thighs/breast, zucchini, carrots, parsnips
Dinner
45312
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch
Dinner
45313
Breakfast
Lunch
Dinner
## Sheet: Jan 8 Week
Day	Meals	Comments
45297	Week Shopping List:	<Starts at dinner Sunday	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	BLT
Dinner	Salad: Rotiserrie chicken
45298
Breakfast	1.NONE
Lunch	Salad: Rotiserrie chicken
Dinner	Snaccs
45299
Breakfast	1.NONE
Lunch	Salad: Rotiserrie chicken
Dinner	Rice; Ground beef with 7 spices
45300
Breakfast	1.NONE
Lunch	Rice; Ground beef with 7 spices
Dinner	Potato; Pork and broccoli/peppers
45301
Breakfast	1.NONE
Lunch	Potato; Pork and broccoli/peppers
Dinner	Spaghetti Squash; Chicken, marina sauce, cheese	Ground beef
45302
Breakfast	1.NONE
Lunch	Spaghetti Squash; Chicken, marina sauce, cheese	Ground beef
Dinner	Chipotle Bowl; Rice, chicken thighs, beans
45303
Breakfast	1.NONE
Lunch	Chipotle Bowl; Rice, chicken thighs, beans
Dinner	4. KD and YD eating out
45304
Breakfast
Lunch
Dinner
45305
Breakfast
Lunch
Dinner
## Sheet: Dec 27 Week
Day	Meals	Comments
45287	Week Shopping List:	<Starts at dinner Sunday	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	BLT
Dinner	Salad; Chicken thighs/breast
45288
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	Salad; Chicken thighs/breast
Dinner	Salmon; Wild Rice, veges	KD lasagna?
45289
Breakfast	1.NONE
Lunch	4. KD and YD eating out	Score?
Dinner	Rice; Thai style, teriyaki sauce, pork
45290
Breakfast	1.NONE
Lunch	Rice; Thai style, teriyaki sauce, pork
Dinner	Pasta; Ground beef
45291
Breakfast	1.NONE
Lunch	Pasta; Ground beef
Dinner	4. KD and YD eating out	A&w?
45292
Breakfast	1.NONE
Lunch	Pancakes; Frozen cottage cheese and yogurt
Dinner	Chipotle Bowl; Rice, chicken thighs, beans
45293	Workday
Breakfast	1.NONE
Lunch	Chipotle Bowl; Rice, chicken thighs, beans
Dinner	Potato; Pork and broccoli/peppers
45294
Breakfast	1.NONE
Lunch	Potato; Pork and broccoli/peppers
Dinner	Salad; rice, egg
45295
Breakfast	1.NONE
Lunch	Salad; rice, egg
Dinner	Quinoa: Chicken shake n bake with veges
45296
Breakfast	1.NONE
Lunch	Quinoa: Chicken shake n bake with veges
Dinner	Pasta; meatballs
45297
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	Pasta; meatballs
Dinner	Bowl; Thai style, rice, pork, pepperz zucchini
45298
Breakfast	1.NONE
Lunch	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Dinner	Bowl; Thai style, rice, pork, pepperz zucchini
## Sheet: Dec 16 Week
Day	Meals	Comments
Saturday - Dec 16	Week Shopping List:	<Starts at dinner Sunday	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast	1.NONE
Lunch	Rice; Pork and zucchini/peppers (sumac & mint)
Dinner	Chicken baguette sandwich
Sunday - Dec 17
Breakfast	Pancakes; Frozen cottage cheese and yogurt	Make chilli for rest of week
Lunch	Chicken baguette sandwich
Dinner	Pasta ground turkey
Monday - Dec 18
Breakfast	1.NONE
Lunch	Pasta ground turkey
Dinner	Beans; Chilli, veges, diced tomato (vegetarian meal)
Tuesday - Dec 19
Breakfast	1.NONE
Lunch	4. KD and YD eating out	Bday lab lunch / design lunch
Dinner	4. KD and YD eating out	Bday dinner with hubby
Wednesday - Dec 20
Breakfast	1.NONE
Lunch	Beans; Chilli, veges, diced tomato (vegetarian meal)
Dinner	Rice; Ground beef with 7 spices
Thursday - Dec 21
Breakfast	1.NONE
Lunch	Rice; Ground beef with 7 spices
Dinner	Butter Chicken; rice, peppers, zucchini
Friday - Dec 22
Breakfast	1.NONE
Lunch	Lasagna kd	YD eating out - plant lunch
Dinner	Butter Chicken; rice, peppers, zucchini
Saturday - Dec 23
Breakfast
Lunch
Dinner
Sunday - Dec 24
Breakfast
Lunch
Dinner
## Sheet: Dec 9 Week
Day	Meals	Comments
Saturday - Dec 9	Week Shopping List:	<Starts at dinner Sunday	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast
Lunch
Dinner	Pasta; Ground beef
Sunday - Dec 10
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	Pasta; Ground beef
Dinner	Chipotle Bowl; Rice, chicken thighs, beans
Monday - Dec 11
Breakfast	1.NONE
Lunch	Chipotle Bowl; Rice, chicken thighs, beans
Dinner	Salad; Chicken thighs/breast
Tuesday - Dec 12
Breakfast	1.NONE
Lunch	Salad; Chicken thighs/breast	KD no lunch
Dinner	Beans; Chilli, veges, diced tomato (vegetarian meal)
Wednesday - Dec 13
Breakfast	1.NONE
Lunch	Beans; Chilli, veges, diced tomato (vegetarian meal)
Dinner	Rice; Pork and zucchini/peppers (sumac & mint)
Thursday - Dec 14
Breakfast	1.NONE
Lunch	Rice; Pork and zucchini/peppers (sumac & mint)
Dinner	Quinoa; chickpeas, carrots, cumin yogurt (vegetarian)
Friday - Dec 15
Breakfast	1.NONE
Lunch	BLT
Dinner	Quinoa; chickpeas, carrots, cumin yogurt (vegetarian)
Saturday - Dec 16
Breakfast
Lunch
Dinner
Sunday - Dec 17
Breakfast
Lunch
Dinner
## Sheet: Dec 2 Week
Day	Meals	Comments
Saturday - Dec 2	Week Shopping List:	<Starts at dinner Sunday	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	Burger; homemade ground beef and salad
Dinner	1.NONE
Sunday - Dec 3
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	chicken thigh with potato & broccoli
Dinner	Salad; Chicken thighs/breast
Monday - Dec 4
Breakfast	1.NONE
Lunch	Salad; Chicken thighs/breast
Dinner	Rice; Thai style, teriyaki sauce, pork
Tuesday - Dec 5
Breakfast	1.NONE
Lunch	Rice; Thai style, teriyaki sauce, pork	YD and KD out
Dinner	Sweet Potato; spiced ground beef, salsa and lime
Wednesday - Dec 6
Breakfast	1.NONE
Lunch	Sweet Potato; spiced ground beef, salsa and lime
Dinner	Pasta; chicken, white sauce, peas, feta (goodfood)
Thursday - Dec 7
Breakfast	1.NONE
Lunch	Pasta; chicken, white sauce, peas, feta (goodfood)
Dinner	Beans; Chilli, veges, diced tomato (vegetarian meal)
Friday - Dec 8
Breakfast	1.NONE
Lunch	Beans; Chilli, veges, diced tomato (vegetarian meal) 	YD out
Dinner	grilled cheese 🧀
Saturday - Dec 9
Breakfast
Lunch
Dinner
Sunday - Dec 10
Breakfast
Lunch
Dinner
## Sheet: Nov 19 Week
Day	Meals	Comments
Saturday	Week Shopping List:	<Starts at dinner Sunday	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	BLT
Dinner	Rice ground turkey
Sunday
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	 ground turkey taco
Dinner	Pasta Brussels sprouts bacon
Monday
Breakfast	1.NONE
Lunch	Pasta Brussels sprouts bacon
Dinner	Salad; Chicken thighs/breast
Tuesday
Breakfast	1.NONE
Lunch	Salad; Chicken thighs/breast	CT
Dinner	Quinoa; zucchini, halloumi, peppers, chicken (goodfood) 	Pemeal
Wednesday
Breakfast	1.NONE
Lunch	Quinoa; zucchini, halloumi, peppers, chicken (goodfood) 	KD out
Dinner	Butter Chicken; rice, peppers, zucchini
Thursday
Breakfast	1.NONE
Lunch	Butter Chicken; rice, peppers, zucchini
Dinner	Potato, ground beef, veges
Friday
Breakfast	1.NONE
Lunch	Potato, ground beef, veges
Dinner	Quesadilla, Chicken breast and cheese
Saturday
Breakfast
Lunch	Quesadilla, Chicken breast and cheese
Dinner	1.NONE
Sunday
Breakfast	1.NONE
Lunch	1.NONE
Dinner	1.NONE
## Sheet: Regular
Day	Meals
Saturday	Week Shopping List:	2.0	3.0	4.0	5.0	6.0	7.0	8.0	9.0	10.0	11.0	12.0	13.0	14.0	15.0
Breakfast	Pancakes; Frozen cottage cheese and yogurt	Remix
Lunch	BLT	Pick a carb	Pick a protein	Pick a vege
Dinner	4. KD and YD eating out	Wild rice 	Chicken breast	Block choy
Sunday
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese	Tasty Wild rice , served with Chicken breast, with a side of Block choy
Lunch	1.NONE
Dinner	BLT
Monday
Breakfast	1.NONE
Lunch	BLT
Dinner	BLT
Tuesday
Breakfast	1.NONE
Lunch	BLT
Dinner	BLT
Wednesday
Breakfast	1.NONE
Lunch	BLT
Dinner	BLT
Thursday
Breakfast	1.NONE
Lunch	BLT
Dinner	BLT
Friday
Breakfast	1.NONE
Lunch	BLT
Dinner	BLT
Saturday
Breakfast	BLT
Lunch	BLT
Dinner	BLT
Sunday
Breakfast	BLT
Lunch	BLT
Dinner	BLT
## Sheet: Serving size modifier
Recipe 	Cottage Cheese Pancakes
Original Recipe 	Modified Recipe
Serving Size 	1.0	Serving Size 	2.0
Item	Amount	Unit	Item	Amount	Unit
Bleach	177.0	ML	Bleach	354	ML
Water	3.8	Litres	Water	7.6	Litres
Sugar	0.6	Cup	Sugar	1.2	Cup
Butter	113.0	G	Butter	226	G
Eggs	2.0	Each	Eggs	4	Each
Vanilla extract 	1.5	Tsp	Vanilla extract 	3	Tsp
Flour	1.5	Cup	Flour	3	Cup
Baking powder	1.75	Tsp	Baking powder	3.5	Tsp
Buttermilk	0.5	Cup	Buttermilk	1	Cup
Apples	2.0	Each	Apples	4	Each
Walnuts 	0.5	Cup	Walnuts 	1	Cup
Original Recipe 	Modified Recipe
Serving Size 	1.0	Serving Size 	10.0
Item	Amount	Unit	Item	Amount	Unit
Brown sugar 	0.333	Cup	Brown sugar 	3.33	Cup
Cinnamon	1.0	Tsp	Cinnamon	10	Tsp
Sugar	0.6	Cup	Sugar	6	Cup
Butter	113.0	G	Butter	1130	G
Eggs	2.0	Each	Eggs	20	Each
Vanilla extract 	1.5	Tsp	Vanilla extract 	15	Tsp
Flour	1.5	Cup	Flour	15	Cup
Baking powder	1.75	Tsp	Baking powder	17.5	Tsp
Buttermilk	0.5	Cup	Buttermilk	5	Cup
Apples	2.0	Each	Apples	20	Each
Walnuts 	0.5	Cup	Walnuts 	5	Cup
Total to purchase	Total to purchase	Rounded up
Bleach	177	ML	=unique(E7:E38)	=SUMIFS(F$1:F$43,E$1:E$43,E47)	=xlookup(E47,E7:E17, G7:G17) 	=SUMIFS(F$1:F$43,E$1:E$43,E47)
Water	3.8	Litres	0
Sugar	1.2	Cup	0
Butter	226	G	0
Eggs	4	Each	0
Vanilla extract 	3	Tsp	0
Flour	3	Cup	0
Baking powder	3.5	Tsp	0
Buttermilk	1	Cup	0
Apples	4	Each	0
Walnuts 	1	Cup	0
	0
	0
	0
	0
	0
	0
... (truncated at 1000 rows)
## Sheet: Copy of Regular
Day	Meals	Comments	Remix
Saturday	Pick a carb	Pick a protein	Pick a vege
Breakfast	Carbless meal	Pork steak	Block choy
Lunch	1.NONE
Dinner	Salad; Chicken thighs/breast, peach	Tasty Carbless meal, served with Pork steak, with a side of Block choy
Sunday
Breakfast	1.NONE
Lunch	1.NONE
Dinner	1.NONE
Monday
Breakfast
Lunch	1.NONE
Dinner	1.NONE
Tuesday
Breakfast
Lunch	1.NONE
Dinner	1.NONE
Wednesday
Breakfast
Lunch	1.NONE
Dinner	1.NONE
Thursday
Breakfast
Lunch	1.NONE
Dinner	1.NONE
Friday
Breakfast
Lunch	1.NONE
Dinner	3.YD Eating out
Saturday
Breakfast	1.NONE
Lunch	1.NONE
Dinner
Sunday
Breakfast
Lunch
Dinner
## Sheet: Unusual
Day	Meals	Comments
Saturday
Breakfast	4. KD and YD eating out
Lunch	BLT
Dinner	Salad; Kafta
Sunday
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	Salad; Kafta
Dinner	Spaghetti Squash; chicken and veges
Monday
Breakfast
Lunch	Spaghetti Squash; chicken and veges
Dinner	Chipotle Bowl; Rice, Pork loin, beans, veges
Tuesday
Breakfast
Lunch	Chipotle Bowl; Rice, Pork loin, beans, veges	< yd
Dinner	Sweet Potato; spiced ground beef, salsa and lime	< kd
Wednesday
Breakfast
Lunch	Sweet Potato; spiced ground beef, salsa and lime	KD out
Dinner	Rice; Chicken thighs/breast, zucchini, carrots, parsnips
Thursday
Breakfast
Lunch	Rice; Chicken thighs/breast, zucchini, carrots, parsnips
Dinner	Pasta; Ground beef
Friday
Breakfast
Lunch	Pasta; Ground beef
Dinner	4. KD and YD eating out
Saturday
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	BLT
Dinner
Sunday
Breakfast
Lunch
Dinner
## Sheet: Copy of Unusual
Day	Meals	Comments
Saturday
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch	4. KD and YD eating out
Dinner	Potato; mashed, chicken thigh, string beans (goodfoodl	<Shake n bake
Sunday
Breakfast	4. KD and YD eating out
Lunch	4. KD and YD eating out
Dinner	Potato; mashed, chicken thigh, string beans (goodfoodl	<rice
Monday
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	1.NONE
Dinner	4. KD and YD eating out
Tuesday
Breakfast
Lunch	Wrap; Rotiserrie chicken	2. KD Eating out
Dinner	Salad, peameal bacon and rice	< add haloomi	< add bacon
Wednesday
Breakfast
Lunch	Salad, peameal bacon and rice
Dinner	Quesadilla, Chicken breast and cheese
Thursday
Breakfast
Lunch	Quesadilla, Chicken breast and cheese
Dinner	Chipotle Bowl; Rice, cubed beef, beans
Friday
Breakfast
Lunch	Chipotle Bowl; Rice, cubed beef, beans
Dinner	3.YD Eating out	KD - lasagna
Saturday
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch
Dinner
Sunday
Breakfast
Lunch	4. KD and YD eating out
Dinner
## Sheet: Past Weeks
45235.0
Day	Meals
Saturday
Breakfast	4. KD and YD eating out
Lunch	BLT
Dinner	Shake n Bake; Chicken breast, Rice, Zucchini
Sunday
Breakfast	Pancakes; Frozen cottage cheese and yogurt
Lunch	Shake n Bake; Chicken breast, Rice, Zucchini
Dinner	Salad; Halloumi, peach, egg
Monday
Breakfast
Lunch	Salad; Halloumi, peach, egg
Dinner	Rice; kousa with ground beef
Tuesday
Breakfast
Lunch	Rice; kousa with ground beef
Dinner	Potato; Pork and broccoli/peppers
Wednesday
Breakfast
Lunch	Potato; Pork and broccoli/peppers
Dinner	Quesadilla, Chicken breast and cheese
Thursday
Breakfast
Lunch	Quesadilla, Chicken breast and cheese
Dinner	quinoa and chickpeas (mealime)
Friday
Breakfast
Lunch	quinoa and chickpeas (mealime)
Dinner	Burger, frozen beef and salad
Saturday
Breakfast	Breakfast; eggs, hashbrown, peppers, guac, goatcheese
Lunch
Dinner	4. KD and YD eating out
Sunday
Breakfast	1.NONE
Lunch
Dinner
45228.0
Day	Meals	Comments	Pre prep meal plan
Saturday
Breakfast	4. KD and YD eating out	Saturday
Lunch	1.NONE	✅ Cut all vegetables for salad. Save some for monday. chop zucchini, carrots and parsnip for rest of week
Dinner	Salad: Rotiserrie chicken
Sunday	Sunday
Breakfast	Pancakes; Frozen cottage cheese and yogurt	Cook veges (and broc) from Saturday and save for sun, Tue, Wed and Thu
Lunch	Salad: Rotiserrie chicken	Cook extra rice for tue/wed - 7 servings of 1/4c
Dinner	Bowl; Thai style, rice, pork, pepperz zucchini	✅ Cook ground beef for monday
Monday
Breakfast
Lunch	Bowl; Thai style, rice, pork, pepperz zucchini	2 pepper, 2 zuch
Dinner	Taco; Ground beef
Tuesday
Breakfast
Lunch	Taco; Ground beef
Dinner	Rice; Chicken thighs/breast, broccoli
Wednesday	Wednesday
Breakfast
Lunch	Rice; Chicken thighs/breast, broccoli	KD out	Add beans and veges already cut to slow cooker
Dinner	Beans; Chilli, veges, diced tomato (vegetarian meal) 	1 peppers, 1x carrot, 1x zuchh
Thursday	Thursday
Breakfast
Lunch	Beans; Chilli, veges, diced tomato (vegetarian meal) 	Cook pasta regular method
Dinner	Pasta; Chicken, rosee sauce	2 peppers, 2 zucchini 	sundried tomato sauce
Friday
Breakfast
Lunch	Pasta; Chicken, rosee sauce
Dinner	Burger, frozen beef and fries 	lettuce bun w/fries
Saturday
Breakfast	1.NONE
Lunch	1.NONE
Dinner
Sunday
Breakfast
Lunch
Dinner
## Sheet: Recipes
Recipe name 	Default serving Size of recipe 	Ingredients 	Qty	Unit
Cottage cheese pancakes 	8.0	Greek yogurt	1000.0	Ml
	Egg white	1000.0	Ml
	Cottage cheese	1000.0	Ml
	Baking powder	1.0	Tbsp
	Sugar	1.0	Tbsp
	Salt	1.0	Tbsp
	Cinnamon	1.0	Tbsp
Blt	1.0	Bread	2.0	Slices
	Mayonnaise 	1.0	Tbsp
	Tomatoe	2.0	Slices
	Lettuce	2.0	Slices
	Bacon 	4.0	Slices
````
