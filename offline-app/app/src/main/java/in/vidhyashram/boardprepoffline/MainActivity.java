package in.vidhyashram.boardprepoffline;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;
import android.text.InputType;
import org.json.*;

import java.io.InputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.*;

/**
 * BoardPrep Offline — fully native Android UI.
 * No WebView, no Internet permission, no third-party runtime libraries.
 */
public class MainActivity extends Activity {
    private static final int NAVY = Color.rgb(20,35,59);
    private static final int BLUE = Color.rgb(40,91,160);
    private static final int BG = Color.rgb(244,246,249);
    private static final int TEXT = Color.rgb(31,43,61);
    private static final int MUTED = Color.rgb(104,117,134);
    private static final String PREFS = "boardprep_offline_native_v1";

    private final ArrayList<JSONObject> bank = new ArrayList<>();
    private final ArrayList<JSONObject> session = new ArrayList<>();
    private final HashSet<String> bookmarks = new HashSet<>();
    private final JSONObject progress = new JSONObject();
    private LinearLayout root, page;
    private Spinner boardSpinner, classSpinner, sourceSpinner, subjectSpinner, chapterSpinner, yearSpinner, countSpinner, modeSpinner, durationSpinner;
    private EditText searchInput, numericInput;
    private TextView feedback;
    private int index = 0;
    private String selectedAnswer = "";
    private boolean checked = false;
    private boolean timedTest = false;
    private boolean finished = false;
    private long millisLeft = 0;
    private CountDownTimer timer;
    private TextView timerLabel;
    private String sessionTitle = "Practice";
    private Button checkButton;
    private final HashMap<String, String> sessionAnswers = new HashMap<>();
    private final HashMap<String, Boolean> sessionCorrect = new HashMap<>();
    private final HashSet<String> sessionManual = new HashSet<>();
    private final HashSet<String> sessionScored = new HashSet<>();

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(NAVY);
        getWindow().setNavigationBarColor(NAVY);
        loadBank();
        loadSavedState();
        renderHome();
    }

    private void loadBank() {
        try (InputStream in = getAssets().open("questions.json")) {
            byte[] bytes = new byte[in.available()];
            int off = 0, n;
            while ((n = in.read(bytes, off, bytes.length - off)) > 0) off += n;
            JSONArray array = new JSONArray(new String(bytes, "UTF-8"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject q = array.optJSONObject(i);
                if (q != null && q.has("id")) bank.add(q);
            }
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("Question library missing")
                .setMessage("The offline question library could not be opened. Rebuild the APK with the question data included.\n\n" + e.getMessage())
                .setPositiveButton("Close", (d,w) -> finish()).show();
        }
        loadImportedClass10();
    }

    private void loadImportedClass10() {
        File data = new File(getFilesDir(), "class10/questions.json");
        if (!data.exists()) return;
        try (InputStream in = new FileInputStream(data)) {
            byte[] bytes = new byte[(int)data.length()]; int off=0,n;
            while(off<bytes.length && (n=in.read(bytes,off,bytes.length-off))>0) off+=n;
            JSONArray rows = new JSONArray(new String(bytes,"UTF-8"));
            for(int k=bank.size()-1;k>=0;k--)if(bank.get(k).optString("id").startsWith("CBSE10-"))bank.remove(k);
            for(int i=0;i<rows.length();i++){
                JSONObject q=rows.optJSONObject(i); if(q==null)continue;
                String old=q.optString("id"); q.put("id","CBSE10-"+old);
                String image=q.optString("sourceImage");
                if(image.startsWith("question_images/")) q.put("sourceImage","local:class10/"+image);
                else q.put("sourceImage","local:class10/"+image.replaceFirst("^.*/question_images/","question_images/"));
                q.put("class","10");q.put("board","CBSE");bank.add(q);
            }
        } catch(Exception e){ Toast.makeText(this,"Could not load imported Class 10 pack: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }

    private void chooseClass10Pack(){
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);intent.setType("application/zip");
        try{startActivityForResult(intent,4102);}catch(Exception e){Toast.makeText(this,"File picker unavailable",Toast.LENGTH_SHORT).show();}
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,android.content.Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=4102||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        File dest=new File(getFilesDir(),"class10");
        try{
            if(dest.exists())deleteTree(dest);dest.mkdirs();
            try(ZipInputStream zin=new ZipInputStream(getContentResolver().openInputStream(data.getData()))){
                ZipEntry entry;byte[] buffer=new byte[32768];
                while((entry=zin.getNextEntry())!=null){
                    if(entry.isDirectory())continue;
                    String name=entry.getName().replace('\\','/');
                    String marker="BoardPrep_Class10_CBSE_Science_2023-2026_UPLOAD/";
                    int markerAt=name.indexOf(marker);if(markerAt<0)continue;
                    String rel=name.substring(markerAt+marker.length());
                    if(!(rel.equals("questions.json")||rel.startsWith("question_images/")))continue;
                    File out=new File(dest,rel);File parent=out.getParentFile();if(parent!=null)parent.mkdirs();
                    try(FileOutputStream fos=new FileOutputStream(out)){int n;while((n=zin.read(buffer))>0)fos.write(buffer,0,n);}
                }
            }
            File json=new File(dest,"questions.json");if(!json.exists())throw new Exception("This is not the expected Class 10 upload ZIP.");
            loadImportedClass10();saveState();int imported=0;for(JSONObject q:bank)if(q.optString("id").startsWith("CBSE10-"))imported++;Toast.makeText(this,"Class 10 pack imported. "+imported+" questions ready.",Toast.LENGTH_LONG).show();renderHome();
        }catch(Exception e){Toast.makeText(this,"Import failed: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
    private void deleteTree(File file){if(file.isDirectory()){File[] children=file.listFiles();if(children!=null)for(File child:children)deleteTree(child);}file.delete();}

    private void loadSavedState() {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        try {
            JSONArray b = new JSONArray(prefs.getString("bookmarks", "[]"));
            for (int i=0;i<b.length();i++) bookmarks.add(b.optString(i));
            JSONObject p = new JSONObject(prefs.getString("progress", "{}"));
            for (Iterator<String> it=p.keys();it.hasNext();) {
                String k=it.next(); progress.put(k,p.optJSONObject(k));
            }
        } catch (Exception ignored) {}
    }

    private void saveState() {
        JSONArray b = new JSONArray();
        for (String id:bookmarks) b.put(id);
        getSharedPreferences(PREFS,MODE_PRIVATE).edit()
            .putString("bookmarks",b.toString())
            .putString("progress",progress.toString()).apply();
    }

    private void basePage(String title, String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        setContentView(root);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(18),dp(13),dp(18),dp(13));
        bar.setBackgroundColor(NAVY);
        TextView mark = text("V",22,Color.WHITE,true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(shape(BLUE,12));
        bar.addView(mark,new LinearLayout.LayoutParams(dp(42),dp(42)));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(12),0,0,0);
        names.addView(text("VIDHYASHRAM",14,Color.WHITE,true));
        names.addView(text("BOARDPREP · OFFLINE",10,Color.rgb(190,207,230),true));
        bar.addView(names,new LinearLayout.LayoutParams(0,-2,1));
        TextView offline=text("● OFFLINE",10,Color.rgb(160,225,183),true);
        bar.addView(offline);
        root.addView(bar);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(17),dp(18),dp(17),dp(24));
        scroll.addView(page);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    }

    private void renderHome() {
        stopTimer();
        basePage("BoardPrep","Study offline");
        page.addView(text("YOUR PERSONAL EXAM PRACTICE SPACE",10,BLUE,true));
        page.addView(text("Prepare with purpose.",30,TEXT,true), margin(0,dp(4),0,dp(5)));
        page.addView(text("Practise original questions and cropped board PYQs. Your question library, images and progress stay on this device.",14,MUTED,false),margin(0,0,0,dp(16)));
        LinearLayout stats=horizontal();
        stats.addView(statCard("QUESTIONS",String.valueOf(bank.size())),new LinearLayout.LayoutParams(0,-2,1));
        stats.addView(statCard("ATTEMPTED",String.valueOf(attemptedCount())),new LinearLayout.LayoutParams(0,-2,1));
        stats.addView(statCard("BOOKMARKS",String.valueOf(bookmarks.size())),new LinearLayout.LayoutParams(0,-2,1));
        page.addView(stats,margin(0,0,0,dp(17)));
        addSection("START A SESSION");
        boardSpinner=addSpinner("Board",new String[]{"CBSE","ISC"});
        classSpinner=addSpinner("Class",new String[]{"10","12"});
        sourceSpinner=addSpinner("Question source",new String[]{"All questions","Practice only","Cropped image PYQs"});
        subjectSpinner=addSpinner("Subject",new String[]{"All subjects"});
        chapterSpinner=addSpinner("Chapter",new String[]{"All chapters"});
        yearSpinner=addSpinner("PYQ year",new String[]{"All years"});
        searchInput=new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setHint("Search topic or chapter");
        searchInput.setTextSize(14);
        searchInput.setPadding(dp(12),dp(9),dp(12),dp(9));
        searchInput.setBackground(shape(Color.WHITE,12));
        addLabel("Search");
        page.addView(searchInput,margin(0,dp(4),0,dp(9)));
        modeSpinner=addSpinner("Session type",new String[]{"Practice — instant feedback","Timed test"});
        countSpinner=addSpinner("Question count",new String[]{"10","20","40","All"});
        durationSpinner=addSpinner("Test duration",new String[]{"15","30","45","60"});
        Button start=button("START PRACTICE  →",BLUE);
        page.addView(start,margin(0,dp(12),0,dp(8)));
        TextView matches=text("",12,MUTED,false);
        page.addView(matches);
        Runnable updateMatches=()->matches.setText(filteredQuestions().size()+" matching questions available");
        Runnable rebuildFilters=()->{refreshDependentFilters();updateMatches.run();};
        AdapterView.OnItemSelectedListener rebuild=new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){rebuildFilters.run();}
            public void onNothingSelected(AdapterView<?> p){}
        };
        AdapterView.OnItemSelectedListener update=new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){updateMatches.run();}
            public void onNothingSelected(AdapterView<?> p){}
        };
        boardSpinner.setOnItemSelectedListener(rebuild);classSpinner.setOnItemSelectedListener(rebuild);
        sourceSpinner.setOnItemSelectedListener(update);subjectSpinner.setOnItemSelectedListener(update);
        chapterSpinner.setOnItemSelectedListener(update);yearSpinner.setOnItemSelectedListener(update);
        searchInput.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){matches.setText(filteredQuestions().size()+" matching questions available");}
            public void afterTextChanged(android.text.Editable e){}
        });
        start.setOnClickListener(v->startSession(filteredQuestions(),"Practice"));
        LinearLayout actions=horizontal();
        Button saved=button("★  Bookmarks",NAVY), mistakes=button("↻  Mistakes",NAVY);
        actions.addView(saved,new LinearLayout.LayoutParams(0,dp(48),1));
        actions.addView(mistakes,new LinearLayout.LayoutParams(0,dp(48),1));
        page.addView(actions,margin(0,dp(9),0,dp(10)));
        Button importPack=button("IMPORT CLASS 10 CROPPED PYQs  ↓",NAVY);
        page.addView(importPack,margin(0,0,0,dp(5)));
        page.addView(text("One-time offline import of your Class 10 Science ZIP. The pack is copied into this app and stays on this phone.",11,MUTED,false),margin(0,0,0,dp(10)));
        importPack.setOnClickListener(v->chooseClass10Pack());
        saved.setOnClickListener(v->{
            ArrayList<JSONObject> list=new ArrayList<>();
            for(JSONObject q:bank)if(bookmarks.contains(q.optString("id")))list.add(q);
            startSession(list,"Bookmarks");
        });
        mistakes.setOnClickListener(v->{
            ArrayList<JSONObject> list=new ArrayList<>();
            for(JSONObject q:bank){JSONObject p=progress.optJSONObject(q.optString("id"));if(p!=null&&p.optInt("attempts")>p.optInt("correct"))list.add(q);}
            startSession(list,"Mistake review");
        });
        TextView info=text("INCLUDED IN THIS EDITION\nClass 10 CBSE Science: 739 cropped PYQs (2023–2026), plus practice questions. Class 12 CBSE and ISC Physics: individual cropped-image PYQs, plus practice questions. Older full-page paper scans are excluded. Numerical items without reliable automatic grading are presented for self-check.",13,MUTED,false);
        info.setPadding(dp(14),dp(14),dp(14),dp(14));
        info.setBackground(shape(Color.WHITE,14));
        page.addView(info,margin(0,0,0,dp(18)));
        page.addView(text("No account · No web access · No ads · Progress stored locally",11,MUTED,false));
        rebuildFilters.run();
    }

    private void refreshDependentFilters() {
        String board=selected(boardSpinner,"CBSE"), cls=selected(classSpinner,"10");
        ArrayList<JSONObject> relevant=new ArrayList<>();
        for(JSONObject q:bank)if(q.optString("board","CBSE").equals(board)&&q.optString("class").equals(cls))relevant.add(q);
        setSpinnerOptions(subjectSpinner,options(relevant,"subject","All subjects"),subjectSpinner.getSelectedItem()==null?null:subjectSpinner.getSelectedItem().toString());
        setSpinnerOptions(chapterSpinner,options(relevant,"chapter","All chapters"),chapterSpinner.getSelectedItem()==null?null:chapterSpinner.getSelectedItem().toString());
        ArrayList<String> years=new ArrayList<>();years.add("All years");
        TreeSet<String> y=new TreeSet<>();for(JSONObject q:relevant)if(q.optBoolean("isPYQ")&&q.has("year"))y.add(q.optString("year"));
        years.addAll(y);setSpinnerOptions(yearSpinner,years,yearSpinner.getSelectedItem()==null?null:yearSpinner.getSelectedItem().toString());
    }

    private ArrayList<String> options(List<JSONObject> list,String key,String first) {
        TreeSet<String> values=new TreeSet<>();for(JSONObject q:list){String s=q.optString(key,"");if(!s.isEmpty()&&!s.equals("null"))values.add(s);}
        ArrayList<String> out=new ArrayList<>();out.add(first);out.addAll(values);return out;
    }

    private void setSpinnerOptions(Spinner spinner,List<String> values,String keep) {
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(a);if(keep!=null){int i=values.indexOf(keep);if(i>=0)spinner.setSelection(i);}
    }

    private ArrayList<JSONObject> filteredQuestions() {
        ArrayList<JSONObject> out=new ArrayList<>();
        String board=selected(boardSpinner,"CBSE"),cls=selected(classSpinner,"10");
        String source=selected(sourceSpinner,"All questions"),subject=selected(subjectSpinner,"All subjects");
        String chapter=selected(chapterSpinner,"All chapters"),year=selected(yearSpinner,"All years");
        String term=searchInput==null?"":searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        for(JSONObject q:bank){
            if(!q.optString("board","CBSE").equals(board)||!q.optString("class").equals(cls))continue;
            boolean pyq=q.optBoolean("isPYQ")&&q.optBoolean("imageFirst")&&q.has("sourceImage");
            if(source.startsWith("Practice")&&pyq)continue;
            if(source.startsWith("Cropped")&&!pyq)continue;
            if(!subject.equals("All subjects")&&!q.optString("subject").equals(subject))continue;
            if(!chapter.equals("All chapters")&&!q.optString("chapter").equals(chapter))continue;
            if(!year.equals("All years")&&!q.optString("year").equals(year))continue;
            if(!term.isEmpty()&&!((q.optString("topic")+" "+q.optString("chapter")+" "+q.optString("id")+" "+q.optString("prompt")).toLowerCase(Locale.ROOT).contains(term)))continue;
            out.add(q);
        }
        return out;
    }

    private void startSession(List<JSONObject> questions,String title) {
        if(questions.isEmpty()){new AlertDialog.Builder(this).setMessage("No questions match this selection.").setPositiveButton("OK",null).show();return;}
        session.clear();session.addAll(questions);
        String count=selected(countSpinner,"20");
        if(!title.equals("Bookmarks")&&!title.equals("Mistake review")&&!count.equals("All")){
            int max=Integer.parseInt(count);if(session.size()>max)session.subList(max,session.size()).clear();
        }
        if(!title.equals("Bookmarks")&&!title.equals("Mistake review"))Collections.shuffle(session);
        sessionTitle=title;index=0;sessionAnswers.clear();sessionCorrect.clear();sessionManual.clear();sessionScored.clear();
        timedTest=selected(modeSpinner,"Practice").startsWith("Timed");
        finished=false;checked=false;selectedAnswer="";
        renderQuestion();
        if(timedTest){long mins=Long.parseLong(selected(durationSpinner,"30"));startTimer(mins*60*1000);}
    }

    private void startTimer(long duration) {
        stopTimer();millisLeft=duration;updateTimerText();
        timer=new CountDownTimer(duration,1000){
            public void onTick(long remaining){millisLeft=remaining;updateTimerText();}
            public void onFinish(){millisLeft=0;updateTimerText();finishSession();}
        }.start();
    }
    private void stopTimer(){if(timer!=null){timer.cancel();timer=null;}}
    private void updateTimerText(){if(timerLabel!=null)timerLabel.setText(String.format(Locale.getDefault(),"%02d:%02d",millisLeft/60000,(millisLeft/1000)%60));}

    private void renderQuestion() {
        stopTimerForRerender();
        JSONObject q=session.get(index);
        numericInput=null;
        basePage("Study","Question "+(index+1));
        LinearLayout top=horizontal();
        Button back=button("← Library",NAVY);top.addView(back,new LinearLayout.LayoutParams(dp(105),dp(44)));
        back.setOnClickListener(v->{stopTimer();renderHome();});
        TextView number=text("QUESTION "+(index+1)+" / "+session.size(),12,BLUE,true);
        number.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
        top.addView(number,new LinearLayout.LayoutParams(0,dp(44),1));page.addView(top);
        LinearLayout meta=horizontal();
        meta.addView(chip(q.optString("board")+" · Class "+q.optString("class")));
        meta.addView(chip(q.optString("subject")));
        if(q.optBoolean("isPYQ"))meta.addView(chip(q.optString("year")+" PYQ"));
        page.addView(meta,margin(0,dp(12),0,dp(8)));
        page.addView(text(q.optString("topic",q.optString("chapter","Question")),22,TEXT,true),margin(0,0,0,dp(10)));
        if(q.optBoolean("imageFirst")&&q.has("sourceImage"))addQuestionImage(q.optString("sourceImage"));
        else if(!q.optString("prompt").isEmpty())page.addView(text(q.optString("prompt"),17,TEXT,false),margin(0,0,0,dp(12)));
        if(q.has("paperCode"))page.addView(text("Paper "+q.optString("paperCode")+" · Question "+q.optString("questionNumber"),11,MUTED,false),margin(0,dp(2),0,dp(10)));
        addSection("YOUR ANSWER");
        LinearLayout answers=new LinearLayout(this);answers.setOrientation(LinearLayout.VERTICAL);
        JSONArray opts=q.optJSONArray("options");
        if(opts!=null&&opts.length()>0){
            for(int i=0;i<opts.length();i++){
                String option=opts.optString(i);
                String key=("ABCD".substring(i,i+1));
                String label;
                if(opts.length()==4&&Arrays.asList("A","B","C","D").contains(option))label="Option "+option;
                else label=key+".  "+option;
                Button b=button(label,option.equals(selectedAnswer)?BLUE:Color.WHITE);
                b.setTextColor(option.equals(selectedAnswer)?Color.WHITE:TEXT);
                b.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);
                b.setCompoundDrawablePadding(dp(7));
                answers.addView(b,margin(0,0,0,dp(8)));
                b.setOnClickListener(v->{selectedAnswer=option;sessionAnswers.put(q.optString("id"),option);checked=false;renderQuestionKeepTimer();});
            }
        } else {
            numericInput=new EditText(this);numericInput.setSingleLine(true);
            numericInput.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
            numericInput.setHint("Enter your answer"+(q.optString("unit").isEmpty()?"":" ("+q.optString("unit")+")"));
            numericInput.setText(sessionAnswers.getOrDefault(q.optString("id"),""));
            numericInput.setTextSize(16);numericInput.setPadding(dp(12),dp(12),dp(12),dp(12));numericInput.setBackground(shape(Color.WHITE,12));
            answers.addView(numericInput,margin(0,0,0,dp(10)));
        }
        page.addView(answers);
        feedback=text("",14,TEXT,false);feedback.setPadding(dp(13),dp(13),dp(13),dp(13));feedback.setBackground(shape(Color.WHITE,12));
        feedback.setVisibility(View.GONE);page.addView(feedback,margin(0,dp(8),0,dp(12)));
        if(checked&&!timedTest)showFeedback(q);
        if(timedTest){
            timerLabel=text("00:00",20,Color.WHITE,true);timerLabel.setGravity(Gravity.CENTER);
            timerLabel.setPadding(dp(15),dp(10),dp(15),dp(10));timerLabel.setBackground(shape(NAVY,12));
            page.addView(timerLabel,margin(0,dp(10),0,dp(10)));updateTimerText();
        }else timerLabel=null;
        if(!timedTest){
            Button checkBtn=button(isManual(q)?"SHOW WORKED SOLUTION":"CHECK ANSWER",BLUE);
            page.addView(checkBtn,margin(0,dp(8),0,dp(8)));
            checkBtn.setOnClickListener(v->checkCurrent());
        }
        LinearLayout nav=horizontal();
        Button prev=button("PREVIOUS",NAVY),next=button(index==session.size()-1?"FINISH":"NEXT  →",BLUE);
        nav.addView(prev,new LinearLayout.LayoutParams(0,dp(48),1));nav.addView(next,new LinearLayout.LayoutParams(0,dp(48),1));
        page.addView(nav,margin(0,dp(7),0,dp(15)));
        prev.setEnabled(index>0);prev.setAlpha(index>0?1f:0.45f);
        prev.setOnClickListener(v->{if(index>0){index--;restoreAnswer();renderQuestionKeepTimer();}});
        next.setOnClickListener(v->{captureAnswer(q);if(index<session.size()-1){index++;restoreAnswer();renderQuestionKeepTimer();}else finishSession();});
        Button mark=button(bookmarks.contains(q.optString("id"))?"★ BOOKMARKED":"☆ BOOKMARK",NAVY);
        page.addView(mark);mark.setOnClickListener(v->{String id=q.optString("id");if(bookmarks.contains(id))bookmarks.remove(id);else bookmarks.add(id);saveState();mark.setText(bookmarks.contains(id)?"★ BOOKMARKED":"☆ BOOKMARK");});
    }

    private void stopTimerForRerender(){ if(timer!=null && !timedTest)stopTimer(); }
    private void renderQuestionKeepTimer(){long remaining=millisLeft;boolean running=timer!=null;if(running)timer.cancel();renderQuestion();if(running&&timedTest)startTimer(remaining);}
    private void restoreAnswer(){JSONObject q=session.get(index);selectedAnswer=sessionAnswers.getOrDefault(q.optString("id"),"");checked=false;}
    private void captureAnswer(JSONObject q){if(numericInput!=null)sessionAnswers.put(q.optString("id"),numericInput.getText().toString());}
    private boolean isManual(JSONObject q){return q.optString("gradingStatus").equals("manual-or-numeric-check")||q.optBoolean("manualCheck")||(q.has("autoGradingReady")&&!q.optBoolean("autoGradingReady"))||(q.optString("class").equals("10")&&q.optString("type").equals("numeric"));}

    private void checkCurrent() {
        JSONObject q=session.get(index);captureAnswer(q);
        String given=sessionAnswers.getOrDefault(q.optString("id"),"").trim();
        if(given.isEmpty()){Toast.makeText(this,"Enter or choose an answer first.",Toast.LENGTH_SHORT).show();return;}
        checked=true;
        if(isManual(q)){sessionManual.add(q.optString("id"));showFeedback(q);return;}
        boolean correct=grade(q,given);
        sessionCorrect.put(q.optString("id"),correct);
        markAttempt(q.optString("id"),correct);sessionScored.add(q.optString("id"));saveState();showFeedback(q);
    }

    private boolean grade(JSONObject q,String given) {
        Object answer=q.opt("answer");
        if(answer instanceof Number){
            try{return Math.abs(Double.parseDouble(given)-((Number)answer).doubleValue())<=q.optDouble("tolerance",0);}catch(Exception e){return false;}
        }
        String target=q.optString("answerKeyLetter",q.optString("answer",""));
        if(target.matches("[A-Da-d]")&&given.matches("[A-Da-d]"))return target.equalsIgnoreCase(given);
        if(target.matches("[A-Da-d]")&&q.optJSONArray("options")!=null){
            JSONArray a=q.optJSONArray("options");int ix="ABCD".indexOf(target.toUpperCase(Locale.ROOT));
            if(ix>=0&&ix<a.length()&&normalize(a.optString(ix)).equals(normalize(given)))return true;
        }
        if(normalize(target).equals(normalize(given)))return true;
        JSONArray accepted=q.optJSONArray("accepted");if(accepted!=null)for(int i=0;i<accepted.length();i++)if(normalize(accepted.optString(i)).equals(normalize(given)))return true;
        return false;
    }

    private void showFeedback(JSONObject q) {
        String id=q.optString("id"),given=sessionAnswers.getOrDefault(id,"");
        boolean manual=isManual(q),correct=sessionCorrect.getOrDefault(id,false);
        String body;
        if(manual)body="SELF-CHECK — Numerical question\nYour response: "+given+"\n\n"+q.optString("workedSolution",q.optString("correctAnswerText",q.optString("explanation","Compare your working with the marking scheme.")));
        else body=(correct?"CORRECT ✓":"NOT QUITE")+"\n"+q.optString("explanation", "Answer: "+q.optString("answerDisplay",q.optString("answer","")));
        feedback.setText(body);feedback.setVisibility(View.VISIBLE);
        if(manual)feedback.setBackground(shape(Color.rgb(231,240,252),12));
        else feedback.setBackground(shape(correct?Color.rgb(225,245,232):Color.rgb(255,235,235),12));
    }

    private void finishSession() {
        if(finished)return;captureAnswer(session.get(index));finished=true;stopTimer();
        int correct=0,wrong=0,manual=0,skipped=0,scored=0;
        StringBuilder review=new StringBuilder();
        for(JSONObject q:session){
            String id=q.optString("id"),given=sessionAnswers.getOrDefault(id,"").trim();
            if(isManual(q)){if(!given.isEmpty())manual++;else skipped++;}
            else {scored++;if(sessionCorrect.containsKey(id)){if(sessionCorrect.get(id))correct++;else wrong++;}else if(!given.isEmpty()){boolean result=grade(q,given);if(result)correct++;else wrong++;if(!sessionScored.contains(id))markAttempt(id,result);}else skipped++;}
            if(review.length()<6000)review.append((review.length()==0?"":"\n\n")).append(q.optString("topic",q.optString("id"))).append("\nYour answer: ").append(given.isEmpty()?"—":given).append("\n").append(isManual(q)?"Self-check":(sessionCorrect.getOrDefault(id,false)?"Correct":"Review answer")).append("\n").append(q.optString("explanation",q.optString("workedSolution","")));
        }
        saveState();
        int total=correct+wrong;int percent=total==0?0:Math.round(correct*100f/total);
        new AlertDialog.Builder(this).setTitle("Session complete")
            .setMessage("Score: "+(total==0?"—":percent+"%")+"\nCorrect: "+correct+"\nIncorrect: "+wrong+"\nSelf-check numericals: "+manual+"\nUnanswered: "+skipped+"\n\n"+review)
            .setPositiveButton("Back to library",(d,w)->renderHome()).setOnCancelListener(d->renderHome()).show();
    }

    private void addQuestionImage(String path) {
        try {
            boolean local=path.startsWith("local:");
            String asset=path.startsWith("www/")?path:"www/"+path;
            InputStream in;
            if(local) in=new FileInputStream(new File(getFilesDir(),path.substring(6)));
            else in=getAssets().open(asset);
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            BitmapFactory.decodeStream(in,null,bounds);in.close();
            int sample=1;while(bounds.outWidth/sample>1600||bounds.outHeight/sample>2000)sample*=2;
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=sample;
            if(local) in=new FileInputStream(new File(getFilesDir(),path.substring(6)));
            else in=getAssets().open(asset);
            Bitmap bitmap=BitmapFactory.decodeStream(in,null,opts);in.close();
            if(bitmap!=null){
                ImageView image=new ImageView(this);image.setImageBitmap(bitmap);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setBackground(shape(Color.WHITE,12));page.addView(image,margin(0,0,0,dp(5)));
                TextView caption=text("Original cropped question · tap to zoom",11,MUTED,false);page.addView(caption,margin(0,0,0,dp(10)));
                image.setOnClickListener(v->showImageDialog(bitmap));
            }
        } catch(Exception e) {page.addView(text("Question image unavailable: "+e.getMessage(),12,Color.RED,false));}
    }

    private void showImageDialog(Bitmap bitmap) {
        ImageView image=new ImageView(this);image.setImageBitmap(bitmap);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        new AlertDialog.Builder(this).setView(image).setPositiveButton("Close",null).show();
    }

    private void markAttempt(String id,boolean correct){JSONObject p=progress.optJSONObject(id);if(p==null)p=new JSONObject();try{p.put("attempts",p.optInt("attempts")+1);if(correct)p.put("correct",p.optInt("correct")+1);progress.put(id,p);}catch(JSONException ignored){}}
    private int attemptedCount(){int n=0;for(Iterator<String> it=progress.keys();it.hasNext();)if(progress.optJSONObject(it.next())!=null)n++;return n;}
    private String normalize(String s){return s==null?"":s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
    private String selected(Spinner s,String fallback){return s==null||s.getSelectedItem()==null?fallback:s.getSelectedItem().toString();}
    private void addSection(String value){page.addView(text(value,10,BLUE,true),margin(0,dp(12),0,dp(8)));}
    private void addLabel(String value){page.addView(text(value,12,TEXT,true),margin(0,dp(7),0,0));}
    private Spinner addSpinner(String label,String[] values){addLabel(label);Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);page.addView(s,margin(0,dp(3),0,dp(5)));return s;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);l.setPadding(0,0,0,0);return l;}
    private View statCard(String label,String value){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(10),dp(12),dp(10),dp(12));l.setBackground(shape(Color.WHITE,12));l.addView(text(label,9,MUTED,true));l.addView(text(value,21,TEXT,true));return l;}
    private TextView chip(String value){TextView t=text(value,10,BLUE,true);t.setPadding(dp(8),dp(6),dp(8),dp(6));t.setBackground(shape(Color.rgb(231,239,250),30));LinearLayout.LayoutParams p=margin(0,0,dp(6),0);return t;}
    private Button button(String value,int color){Button b=new Button(this);b.setText(value);b.setAllCaps(false);b.setTextSize(13);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setTextColor(color==Color.WHITE?TEXT:Color.WHITE);b.setPadding(dp(12),dp(6),dp(12),dp(6));b.setBackground(shape(color,12));return b;}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(color==Color.WHITE)d.setStroke(dp(1),Color.rgb(224,229,237));return d;}
    private LinearLayout.LayoutParams margin(int left,int top,int right,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(left,top,right,bottom);return p;}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override public void onBackPressed(){if(timer!=null){stopTimer();}renderHome();}
}
