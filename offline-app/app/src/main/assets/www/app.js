(() => {
'use strict';
const practice=(window.BOARDPREP_PRACTICE_BANK||[]).filter(q=>q&&q.id);
const pyqs=(window.BOARDPREP_IMAGE_PYQS||[]).filter(q=>q&&q.id&&q.sourceImage&&String(q.class)==='12');
const class10Pyqs=(window.BOARDPREP_CLASS10_PYQS||[]).filter(q=>q&&q.id&&q.sourceImage&&String(q.class)==='10'&&q.board==='CBSE');
const $=id=>document.getElementById(id);
const keys={progress:'bp-offline-progress-v1',bookmarks:'bp-offline-bookmarks-v1'};
const read=(k,d)=>{try{return JSON.parse(localStorage.getItem(k))??d}catch{return d}};
const state={progress:read(keys.progress,{}),bookmarks:read(keys.bookmarks,[]),session:[],answers:{},checked:{},index:0,mode:'practice',timer:null,seconds:0,kind:'normal',finished:false};
const save=()=>{localStorage.setItem(keys.progress,JSON.stringify(state.progress));localStorage.setItem(keys.bookmarks,JSON.stringify(state.bookmarks));};
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const isImage=q=>!!(q.imageFirst&&q.isPYQ&&q.sourceImage);
const isManual=q=>q.type==='numeric'||q.gradingStatus==='manual-or-numeric-check'||q.autoGradingReady===false;
const all=()=>[...practice,...pyqs,...class10Pyqs];
const unique=a=>[...new Set(a.filter(Boolean))].sort((x,y)=>String(x).localeCompare(String(y)));
function filtered(){
 const board=$('boardFilter').value,cl=$('classFilter').value,src=$('sourceFilter').value,sub=$('subjectFilter').value,chap=$('chapterFilter').value,yr=$('yearFilter').value,term=$('searchFilter').value.trim().toLowerCase();
 return all().filter(q=>String(q.class)===cl&&q.board===board&&(src==='all'||(src==='pyq'?isImage(q):!isImage(q)))&&(sub==='*'||q.subject===sub)&&(chap==='*'||q.chapter===chap)&&(yr==='*'||String(q.year||'')===yr)&&(!term||[q.topic,q.chapter,q.prompt,q.id,q.paperCode].join(' ').toLowerCase().includes(term)));
}
function refreshFilters(){
 const board=$('boardFilter').value,cl=$('classFilter').value;
 const list=all().filter(q=>q.board===board&&String(q.class)===cl);
 const sub=$('subjectFilter'),oldSub=sub.value;sub.innerHTML='<option value="*">All subjects</option>'+unique(list.map(q=>q.subject)).map(s=>'<option>'+esc(s)+'</option>').join('');if([...sub.options].some(o=>o.value===oldSub))sub.value=oldSub;
 const chap=$('chapterFilter'),oldChap=chap.value;chap.innerHTML='<option value="*">All chapters</option>'+unique(list.map(q=>q.chapter)).map(s=>'<option>'+esc(s)+'</option>').join('');if([...chap.options].some(o=>o.value===oldChap))chap.value=oldChap;
 const years=$('yearFilter'),oldYear=years.value;years.innerHTML='<option value="*">All years</option>'+unique(list.filter(isImage).map(q=>q.year)).map(y=>'<option>'+esc(y)+'</option>').join('');if([...years.options].some(o=>o.value===oldYear))years.value=oldYear;
 updateCount();
}
function updateCount(){const n=filtered().length;$('filterCount').textContent=n+' matching questions available';$('startBtn').disabled=!n;$('startBtn').innerHTML='Start '+( $('modeFilter').value==='test'?'timed test':'practice')+' <span>→</span>';}
function stats(){const entries=Object.values(state.progress),done=entries.filter(x=>x.attempts>0),correct=done.reduce((s,x)=>s+x.correct,0),total=done.reduce((s,x)=>s+x.attempts,0);$('totalCount').textContent=all().length;$('solvedCount').textContent=total;$('accuracyCount').textContent=total?Math.round(correct/total*100)+'%':'—';$('bookmarkCount').textContent=state.bookmarks.length;}
function show(view){['homeView','studyView','resultView'].forEach(id=>$(id).classList.toggle('hidden',id!==view));window.scrollTo(0,0);}
function shuffle(a){const b=[...a];for(let i=b.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[b[i],b[j]]=[b[j],b[i]];}return b;}
function start(list,kind='normal'){
 if(!list.length){toast('No questions in this selection.');return;}
 let selected=[...list];const count=$('countFilter').value;if(kind==='normal'&&count!=='all')selected=selected.slice(0,Number(count));if($('shuffleFilter').checked)selected=shuffle(selected);
 state.session=selected;state.answers={};state.checked={};state.index=0;state.mode=$('modeFilter').value;state.kind=kind;state.finished=false;
 $('sessionModeLabel').textContent=kind==='bookmarks'?'BOOKMARK REVIEW':kind==='mistakes'?'MISTAKE REVIEW':state.mode==='test'?'TIMED TEST':'PRACTICE SESSION';
 $('sessionTitle').textContent=kind==='bookmarks'?'Your saved questions':kind==='mistakes'?'Questions to improve':'Your questions';
 $('sessionInfo').textContent=selected.length+' questions · '+selected[0].board+' · Class '+selected[0].class;
 $('timerBox').classList.toggle('hidden',state.mode!=='test');
 if(state.timer)clearInterval(state.timer);
 if(state.mode==='test'){state.seconds=Number($('durationFilter').value)*60;tick();state.timer=setInterval(()=>{state.seconds--;tick();if(state.seconds<=0)finish();},1000);}
 $('finishTestBtn').classList.toggle('hidden',state.mode!=='test');$('checkBtn').classList.toggle('hidden',state.mode==='test');show('studyView');renderQuestion();
}
function tick(){const m=Math.floor(state.seconds/60),s=state.seconds%60;$('timerText').textContent=String(m).padStart(2,'0')+':'+String(s).padStart(2,'0');if(state.seconds<60)$('timerBox').style.background='#fde5e5';}
function current(){return state.session[state.index];}
function selectedAnswer(q){return state.answers[q.id]??'';}
function renderQuestion(){
 const q=current(),idx=state.index;const answered=Object.keys(state.answers).length;
 $('questionCounter').textContent='Question '+(idx+1)+' of '+state.session.length;$('answeredCounter').textContent=answered+' answered';$('progressBar').style.width=((idx+1)/state.session.length*100)+'%';
 $('questionMeta').innerHTML='<span class="tag">'+esc(q.board)+' · Class '+esc(q.class)+'</span><span class="tag">'+esc(q.subject)+'</span><span class="tag">'+esc(q.chapter||q.topic||'Practice')+'</span>'+(isImage(q)?'<span class="tag pyq">'+esc(q.year)+' PYQ · CROPPED IMAGE</span>':'<span class="tag">PRACTICE</span>');
 const bookmarked=state.bookmarks.includes(q.id);$('bookmarkCurrentBtn').textContent=bookmarked?'★':'☆';
 const body=$('questionBody');body.innerHTML=isImage(q)?'<div class="image-question"><img class="question-image" id="questionImage" src="'+esc(q.sourceImage)+'" alt="Original cropped question image" loading="eager"><div class="image-caption">Original cropped question · '+esc(q.paperCode||q.year)+' · Tap image to zoom</div></div>':'<div>'+esc(q.prompt||q.topic||'Question')+'</div>';
 const img=$('questionImage');if(img)img.addEventListener('click',()=>openImage(q.sourceImage));
 const area=$('answerArea');const answer=selectedAnswer(q);const locked=state.mode==='practice'&&!!state.checked[q.id];
 if(q.type==='mcq'||q.questionType==='mcq'||q.options?.length){
  const options=q.options||[];area.innerHTML=options.map((o,i)=>'<button class="answer-option '+(answer===String(o)?'selected':'')+'" data-answer="'+esc(o)+'" '+(locked?'disabled':'')+'><span class="option-key">'+String.fromCharCode(65+i)+'</span><span>'+esc(o)+'</span></button>').join('');
  area.querySelectorAll('[data-answer]').forEach(btn=>btn.addEventListener('click',()=>{if(state.mode==='test'||!state.checked[q.id]){state.answers[q.id]=btn.dataset.answer;renderQuestion();}}));
 }else{area.innerHTML='<input id="numericAnswer" class="answer-input" placeholder="Type your answer" value="'+esc(answer)+'" '+(locked?'disabled':'')+'>';const inp=$('numericAnswer');inp.addEventListener('input',()=>state.answers[q.id]=inp.value);}
 const fb=$('feedbackArea');fb.classList.add('hidden');fb.classList.remove('wrong');if(state.checked[q.id]&&state.mode==='practice'){const result=state.checked[q.id];fb.classList.remove('hidden');if(result.manual){fb.classList.remove('wrong');fb.innerHTML='<strong>Self-check — numerical question</strong><p>Your answer: '+esc(result.given??'—')+'</p><p>'+esc(q.workedSolution||q.correctAnswerText||q.explanation||'Compare your working with your original paper or marking scheme.')+'</p>';}else{const good=result.correct;fb.classList.toggle('wrong',!good);fb.innerHTML='<strong>'+(good?'Correct answer ✓':'Not quite — keep practising')+'</strong>'+esc(q.explanation||'Correct answer: '+String(q.answer??''));}}
 $('prevBtn').disabled=idx===0;$('nextBtn').classList.toggle('hidden',idx===state.session.length-1);$('nextBtn').textContent='Next →';$('nextBtn').disabled=false;
}
function normalize(v){return String(v??'').trim().toLowerCase().replace(/\s+/g,' ');}
function check(){
 const q=current(),given=state.answers[q.id];if(given===undefined||String(given).trim()===''){toast('Choose or enter an answer first.');return;}
 if(isManual(q)){state.checked[q.id]={manual:true,given};renderQuestion();return;}
 const target=q.answer??q.answerDisplay??q.accepted?.[0]??'';let correct;
 if(typeof target==='number'){const n=Number(given);correct=Number.isFinite(n)&&Math.abs(n-target)<=Number(q.tolerance||0);}
 else if(Array.isArray(q.accepted)){correct=[target,...q.accepted].some(x=>normalize(x)===normalize(given));}
 else if(q.answerKeyLetter&&/^[A-D]$/i.test(String(given))){correct=String(given).toUpperCase()===String(q.answerKeyLetter).toUpperCase();}
 else if(q.options&&/^[A-D]$/i.test(String(target))){correct=String(given).toUpperCase()===String(target).toUpperCase()||normalize(given)===normalize(q.options['ABCD'.indexOf(String(target).toUpperCase())]);}
 else correct=normalize(given)===normalize(target);
 state.checked[q.id]={correct,given,target};const old=state.progress[q.id]||{attempts:0,correct:0};old.attempts++;if(correct)old.correct++;state.progress[q.id]=old;save();stats();renderQuestion();
}
function finish(){
 if(state.finished)return;state.finished=true;if(state.timer)clearInterval(state.timer);
 const rows=state.session.map(q=>{const given=state.answers[q.id];if(isManual(q))return {...q,given,correct:null,manual:true};if(state.checked[q.id])return {...q,given,correct:state.checked[q.id].correct};const target=q.answer??q.answerDisplay??'';let correct=false;if(given!==undefined){if(typeof target==='number')correct=Math.abs(Number(given)-target)<=Number(q.tolerance||0);else if(q.options&&/^[A-D]$/i.test(String(target)))correct=normalize(given)===normalize(q.options['ABCD'.indexOf(String(target).toUpperCase())])||String(given).toUpperCase()===String(target).toUpperCase();else correct=normalize(given)===normalize(target);}const old=state.progress[q.id]||{attempts:0,correct:0};if(given!==undefined&&String(given).trim()){old.attempts++;if(correct)old.correct++;state.progress[q.id]=old;}return {...q,given,correct};});
 save();stats();const correct=rows.filter(x=>!x.manual&&x.correct===true).length,wrong=rows.filter(x=>!x.manual&&x.given!==undefined&&!x.correct).length,manual=rows.filter(x=>x.manual&&x.given!==undefined&&String(x.given).trim()).length,skip=rows.length-correct-wrong-manual,scored=rows.filter(x=>!x.manual).length,percent=scored?Math.round(correct/scored*100):0;
 $('resultTitle').textContent=percent>=80?'Excellent work.':percent>=50?'Good progress.':'Keep going — you can improve.';$('resultSubtitle').textContent=rows.length+' questions reviewed. Numerical items are for self-check and are excluded from the accuracy score.';$('resultCorrect').textContent=correct;$('resultWrong').textContent=wrong;$('resultSkipped').textContent=skip+manual;$('resultPercent').textContent=scored?percent+'%':'—';
 $('resultReview').innerHTML=rows.map((q,i)=>'<article class="review-item"><strong>'+(i+1)+'. '+esc(q.topic||q.prompt||q.id)+'</strong><p class="'+(q.manual?'':q.correct?'review-good':'review-bad')+'">'+(q.manual?'Self-check':q.correct?'Correct':q.given!==undefined?'Incorrect':'Unanswered')+' · Your answer: '+esc(q.given??'—')+' · Key: '+esc((q.correctAnswerText||q.answer||q.answerDisplay||'—'))+'</p><p>'+esc(q.workedSolution||q.explanation||'')+'</p></article>').join('');
 show('resultView');
}
function toast(msg){const t=$('toast');t.textContent=msg;t.classList.remove('hidden');setTimeout(()=>t.classList.add('hidden'),2200);}
function openImage(src){$('modalImage').src=src;$('imageModal').classList.remove('hidden');}
function closeImage(){$('imageModal').classList.add('hidden');$('modalImage').src='';}
function reviewBookmarks(){const list=all().filter(q=>state.bookmarks.includes(q.id));$('sourceFilter').value='all';start(list,'bookmarks');}
function reviewMistakes(){const ids=Object.entries(state.progress).filter(([,v])=>v.attempts>v.correct).map(([id])=>id);start(all().filter(q=>ids.includes(q.id)),'mistakes');}
$('boardFilter').addEventListener('change',refreshFilters);$('classFilter').addEventListener('change',()=>{if($('classFilter').value==='10'&&$('boardFilter').value==='ISC')$('boardFilter').value='CBSE';refreshFilters();});
['sourceFilter','subjectFilter','chapterFilter','yearFilter','searchFilter'].forEach(id=>$(id).addEventListener(id==='searchFilter'?'input':'change',updateCount));
$('modeFilter').addEventListener('change',updateCount);$('startBtn').addEventListener('click',()=>start(filtered()));
$('backBtn').addEventListener('click',()=>{if(state.timer)clearInterval(state.timer);show('homeView');});
$('prevBtn').addEventListener('click',()=>{if(state.index>0){state.index--;renderQuestion();}});
$('nextBtn').addEventListener('click',()=>{if(state.index<state.session.length-1){state.index++;renderQuestion();}});
$('checkBtn').addEventListener('click',check);$('finishTestBtn').addEventListener('click',finish);
$('bookmarkCurrentBtn').addEventListener('click',()=>{const id=current().id;if(state.bookmarks.includes(id))state.bookmarks=state.bookmarks.filter(x=>x!==id);else state.bookmarks.push(id);save();stats();renderQuestion();toast(state.bookmarks.includes(id)?'Bookmarked for later.':'Bookmark removed.');});
$('bookmarksBtn').addEventListener('click',reviewBookmarks);$('mistakesBtn').addEventListener('click',reviewMistakes);
$('resultHomeBtn').addEventListener('click',()=>show('homeView'));$('closeImageModal').addEventListener('click',closeImage);$('imageModal').addEventListener('click',e=>{if(e.target===$('imageModal'))closeImage();});
document.addEventListener('keydown',e=>{if(e.key==='Escape')closeImage();});
refreshFilters();stats();show('homeView');
})();