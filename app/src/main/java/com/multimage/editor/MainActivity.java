package com.multimage.editor;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import org.json.*;

public class MainActivity extends Activity {
 static final int PICK=10, LEARN=11, EXPORT=12;
 final ArrayList<Uri> inputs=new ArrayList<>();
 final ArrayList<Entry> library=new ArrayList<>();
 final ArrayList<Actor> actors=new ArrayList<>();
 final Random random=new Random();
 LinearLayout body; ImageView preview; EditText query;
 Bitmap result; boolean editing=false; int mode=0, angle=0, nextId=1; boolean overlay=false;
 String prompt=""; int page=0;
 static class Entry { String id,tag; Entry(String a,String b){id=a;tag=b;} }
 static class Actor {
  int id; String gender="Unspecified",ref="None";
  float[][] joints={{.5f,.12f},{.5f,.25f},{.3f,.30f},{.7f,.30f},{.22f,.48f},{.78f,.48f},{.28f,.61f},{.72f,.61f},{.5f,.54f},{.37f,.57f},{.63f,.57f},{.34f,.76f},{.66f,.76f},{.32f,.92f},{.68f,.92f}};
  Actor(int i){id=i;}
 }
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);load();actors.add(new Actor(nextId++));actors.add(new Actor(nextId++));show(0);}
 TextView label(String t){TextView v=new TextView(this);v.setText(t);v.setTextColor(0xffe6e8fa);v.setTextSize(15);v.setPadding(0,dp(8),0,dp(8));return v;}
 void btn(LinearLayout parent,String name,Runnable action){Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setOnClickListener(v->action.run());parent.addView(b,new LinearLayout.LayoutParams(-1,-2));}
 LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(0);body.addView(r);return r;}
 void tab(LinearLayout r,String name,int n){Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setOnClickListener(v->show(n));r.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void show(int p){
  if(query!=null&&page==0)prompt=query.getText().toString();query=null;page=p;
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(12),dp(10),dp(12),dp(8));root.setBackgroundColor(0xff151626);
  TextView title=label("Multi-Image Editor  •  v0.3 preview");title.setTextSize(22);root.addView(title);
  LinearLayout nav=new LinearLayout(this);root.addView(nav);tab(nav,"Editor",0);tab(nav,"Library",1);tab(nav,"Poses",2);tab(nav,"Generate",3);
  ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);setContentView(root);
  if(p==0)editor();if(p==1)libraryPage();if(p==2)posePage();if(p==3)generationPage();
 }
 void picker(int request){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,request);}
 @Override protected void onActivityResult(int request,int status,Intent data){
  super.onActivityResult(request,status,data);if(status!=RESULT_OK||data==null)return;
  if(request==EXPORT){if(result!=null)try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null||!result.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();toast("PNG exported");}catch(Exception e){toast("Export failed");}return;}
  ArrayList<Uri> selected=new ArrayList<>();if(data.getClipData()!=null){for(int k=0;k<data.getClipData().getItemCount();k++)selected.add(data.getClipData().getItemAt(k).getUri());}else if(data.getData()!=null)selected.add(data.getData());
  if(request==PICK){for(Uri u:selected){try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}if(inputs.size()<12&&!inputs.contains(u))inputs.add(u);}show(0);}
  if(request==LEARN){EditText tag=new EditText(this);tag.setHint("Collection or tags");new AlertDialog.Builder(this).setTitle("Import images you have permission to use").setView(tag).setNegativeButton("Cancel",null).setPositiveButton("Import",(d,w)->{for(Uri u:selected){if(library.size()>=200)break;Bitmap b=read(u,1024);if(b==null)continue;String id=UUID.randomUUID().toString();File f=new File(getFilesDir(),id+".jpg");try(FileOutputStream out=new FileOutputStream(f)){if(!b.compress(Bitmap.CompressFormat.JPEG,90,out))throw new IOException();library.add(new Entry(id,tag.getText().toString().trim()));}catch(Exception e){f.delete();}finally{b.recycle();}}save();show(1);}).show();}
 }
 Bitmap read(Uri u,int max){try{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,o);}if(o.outWidth<=0||o.outHeight<=0)return null;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>max*2)o.inSampleSize*=2;o.inJustDecodeBounds=false;try(InputStream in=getContentResolver().openInputStream(u)){return BitmapFactory.decodeStream(in,null,o);}}catch(Exception e){return null;}}
 Uri libUri(Entry e){return Uri.fromFile(new File(getFilesDir(),e.id+".jpg"));}
 void save(){try{JSONArray a=new JSONArray();for(Entry e:library){JSONObject j=new JSONObject();j.put("id",e.id);j.put("tag",e.tag);a.put(j);}getPreferences(0).edit().putString("library",a.toString()).apply();}catch(Exception ignored){}}
 void load(){try{JSONArray a=new JSONArray(getPreferences(0).getString("library","[]"));for(int i=0;i<a.length();i++){JSONObject j=a.getJSONObject(i);String id=j.getString("id");if(new File(getFilesDir(),id+".jpg").isFile())library.add(new Entry(id,j.getString("tag")));}}catch(Exception ignored){}}

 void generationPage(){
  body.addView(label("OFFLINE GENERATION • Setup preview"));
  body.addView(label("Model target: MediaPipe / mobile diffusion. This preview saves generation requests but cannot generate images yet."));
  android.app.ActivityManager am=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE);
  android.app.ActivityManager.MemoryInfo mem=new android.app.ActivityManager.MemoryInfo();am.getMemoryInfo(mem);
  double ram=mem.totalMem/1073741824.0, free=getFilesDir().getUsableSpace()/1073741824.0;
  body.addView(label(String.format(java.util.Locale.US,"Device RAM: %.1f GiB  •  Free storage: %.1f GiB",ram,free)));
  body.addView(label(ram>=7.0?"Memory: suitable for initial compatibility testing; actual model performance not verified.":"Memory: below the recommended 8 GB device class. Generation may be slow or unavailable."));
  body.addView(label("Model pack: not installed or validated"));
  body.addView(label("Local prompt and image safety checks: not yet validated"));
  android.content.SharedPreferences prefs=getPreferences(0);
  EditText description=new EditText(this);description.setHint("Describe a new image, environment or art style");description.setMinLines(3);description.setGravity(Gravity.TOP|Gravity.START);description.setText(prefs.getString("generation_draft",""));body.addView(description);
  EditText seed=new EditText(this);seed.setHint("Seed (0 to 2147483647)");seed.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);seed.setText(prefs.getString("generation_seed","42"));body.addView(seed);
  TextView count=label("Diffusion steps: "+prefs.getInt("generation_steps",20));body.addView(count);
  SeekBar steps=new SeekBar(this);steps.setMax(36);steps.setProgress(Math.max(0,Math.min(36,prefs.getInt("generation_steps",20)-4)));body.addView(steps);
  steps.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int progress,boolean user){count.setText("Diffusion steps: "+(progress+4));}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  btn(body,"Save generation draft",()->{
   String draft=description.getText().toString().trim();if(draft.isEmpty()||draft.length()>2000){toast("Enter a description between 1 and 2000 characters");return;}
   try{int n=Integer.parseInt(seed.getText().toString());if(n<0)throw new NumberFormatException();prefs.edit().putString("generation_draft",draft).putString("generation_seed",String.valueOf(n)).putInt("generation_steps",steps.getProgress()+4).apply();toast("Saved locally; no generation performed");}catch(NumberFormatException e){toast("Enter a valid seed");}
  });
  Button disabled=new Button(this);disabled.setText("Generate • engine unavailable");disabled.setEnabled(false);body.addView(disabled);
  body.addView(label("Future releases require an approved model pack and working offline safety checks before enabling generation. Image-to-image editing and pose/reference conditioning are separate integration milestones."));
 }
 void editor(){
  body.addView(label("OFFLINE EDITOR • Local AI portrait segmentation + prompt commands"));
  btn(body,"Import main + reference images ("+inputs.size()+"/12)",()->picker(PICK));
  for(int i=0;i<inputs.size();i++){final int k=i;LinearLayout r=row();ImageView thumb=new ImageView(this);thumb.setImageBitmap(read(inputs.get(i),160));thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);r.addView(thumb,new LinearLayout.LayoutParams(dp(54),dp(54)));TextView l=label(i==0?"Main image":"Reference "+(i+1));r.addView(l,new LinearLayout.LayoutParams(0,-2,1));Button remove=new Button(this);remove.setText("Remove");remove.setOnClickListener(v->{inputs.remove(k);show(0);});r.addView(remove);}
  query=new EditText(this);query.setHint("Try: remove background, blur background, grayscale");query.setText(prompt);body.addView(query);
  Spinner source=spinner(new String[]{"Imported images only","Imported + matching library","Matching library only"},mode);body.addView(source);source.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int pos,long id){mode=pos;}public void onNothingSelected(AdapterView<?> a){}});
  Switch layer=new Switch(this);layer.setText("Overlay instead of grid");layer.setChecked(overlay);layer.setOnCheckedChangeListener((v,c)->overlay=c);body.addView(layer);
  btn(body,"Rotate main 90°",()->{angle=(angle+90)%360;toast("Rotation "+angle+"°");});
  btn(body,"Edit by prompt (offline)",()->editPrompt());
  btn(body,"Supported commands",()->new AlertDialog.Builder(this).setTitle("Offline prompt commands").setMessage(OfflineEditor.HELP).setPositiveButton("OK",null).show());
  btn(body,"Compose preview",()->compose());
  preview=new ImageView(this);preview.setAdjustViewBounds(true);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);if(result!=null)preview.setImageBitmap(result);body.addView(preview,new LinearLayout.LayoutParams(-1,dp(320)));
  btn(body,"Export PNG",()->{if(result==null){toast("Edit, compose or render a pose first");return;}Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/png");i.putExtra(Intent.EXTRA_TITLE,"MultiImageEditor.png");startActivityForResult(i,EXPORT);});
 }
 void editPrompt(){
  if(editing){toast("An edit is already running");return;}
  if(inputs.isEmpty()){toast("Import a main image first");return;}
  String command=query.getText().toString().trim();prompt=command;
  OfflineEditor.Op op=OfflineEditor.parse(command);
  if(op==null){toast("Unsupported prompt. See Supported commands.");return;}
  Uri source=inputs.get(0);Uri reference=null;
  if(op==OfflineEditor.Op.REPLACE){
   if(inputs.size()>1)reference=inputs.get(1);
   if(reference==null){toast("Import a background as image 2");return;}
  }
  final Uri ref=reference;
  editing=true;toast("Processing locally...");
  new Thread(()->{
   Bitmap output=null,original=null,background=null;String error=null;
   try{
    original=read(source,1024);if(original==null)throw new IOException("Cannot read main image");
    if(ref!=null){background=read(ref,1024);if(background==null)throw new IOException("Cannot read image 2");}
    output=OfflineEditor.apply(original,background,op);
   }catch(Exception e){error=e.getMessage()==null?"Offline edit failed":e.getMessage();}
   finally{if(original!=null&&original!=output)original.recycle();if(background!=null&&background!=output)background.recycle();}
   final Bitmap finished=output;final String message=error;
   runOnUiThread(()->{editing=false;if(isFinishing()||isDestroyed()){if(finished!=null)finished.recycle();return;}if(finished==null){toast(message==null?"Offline edit failed":message);return;}result=finished;if(page==0&&preview!=null)preview.setImageBitmap(result);toast("Offline edit complete");});
  }).start();
 }
 Spinner spinner(String[] values,int index){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setSelection(Math.max(0,Math.min(index,values.length-1)));return s;}
 void compose(){
  prompt=query.getText().toString();ArrayList<Uri> all=new ArrayList<>();if(mode!=2)all.addAll(inputs);
  if(mode!=0){String q=prompt.trim().toLowerCase(Locale.ROOT);for(Entry e:library){if(all.size()>=12)break;if(!q.isEmpty()&&e.tag.toLowerCase(Locale.ROOT).contains(q))all.add(libUri(e));}}
  if(all.isEmpty()){toast("Import images or enter a matching library tag");return;}
  Bitmap b=Bitmap.createBitmap(1024,1024,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(0xff171827);Paint p=new Paint(3);int cols=(int)Math.ceil(Math.sqrt(all.size()));int rows=(all.size()+cols-1)/cols;int used=0;
  for(int i=0;i<all.size();i++){Bitmap img=read(all.get(i),1024);if(img==null)continue;if(i==0&&angle!=0){Matrix m=new Matrix();m.postRotate(angle);Bitmap rotated=Bitmap.createBitmap(img,0,0,img.getWidth(),img.getHeight(),m,true);if(rotated!=img)img.recycle();img=rotated;}RectF cell;if(overlay){cell=new RectF(0,0,1024,1024);p.setAlpha(i==0?255:105);}else{cell=new RectF((i%cols)*1024f/cols,(i/cols)*1024f/rows,((i%cols)+1)*1024f/cols,((i/cols)+1)*1024f/rows);p.setAlpha(255);}float scale=Math.min(cell.width()/img.getWidth(),cell.height()/img.getHeight());float w=img.getWidth()*scale,h=img.getHeight()*scale;c.drawBitmap(img,null,new RectF(cell.centerX()-w/2,cell.centerY()-h/2,cell.centerX()+w/2,cell.centerY()+h/2),p);img.recycle();used++;}
  if(used==0){b.recycle();toast("No readable images");return;}result=b;preview.setImageBitmap(b);toast("Composed "+used+" images");
 }
 void libraryPage(){body.addView(label("LEARNED LIBRARY • Local tagged references, not model training"));btn(body,"Import images",()->picker(LEARN));for(Entry e:new ArrayList<>(library)){LinearLayout r=row();ImageView img=new ImageView(this);img.setImageBitmap(read(libUri(e),128));img.setScaleType(ImageView.ScaleType.CENTER_CROP);r.addView(img,new LinearLayout.LayoutParams(dp(60),dp(60)));TextView l=label(e.tag.isEmpty()?"Untagged":e.tag);r.addView(l,new LinearLayout.LayoutParams(0,-2,1));Button del=new Button(this);del.setText("Delete");del.setOnClickListener(v->{new AlertDialog.Builder(this).setMessage("Delete this local reference?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{new File(getFilesDir(),e.id+".jpg").delete();library.remove(e);save();show(1);}).show();});r.addView(del);}}
 void posePage(){body.addView(label("POSE STUDIO • Drag joints; assign each actor separately"));PoseView pv=new PoseView();body.addView(pv,new LinearLayout.LayoutParams(-1,dp(300)));
  btn(body,"Add skeleton",()->{if(actors.size()<6){actors.add(new Actor(nextId++));show(2);}});
  btn(body,"Randomize standing poses",()->{for(Actor a:actors){for(int j:new int[]{4,5,6,7,11,12,13,14}){a.joints[j][0]=Math.max(.06f,Math.min(.94f,a.joints[j][0]+(random.nextFloat()-.5f)*.18f));}}pv.invalidate();});
  for(Actor a:new ArrayList<>(actors)){body.addView(label("Skeleton "+a.id+" • Gender / Reference ID"));String[] genders={"Unspecified","Female","Male","Nonbinary","Other"};Spinner s=spinner(genders,Arrays.asList(genders).indexOf(a.gender));body.addView(s);s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int position,long id){a.gender=genders[position];pv.invalidate();}public void onNothingSelected(AdapterView<?> p){}});
   ArrayList<String> ids=new ArrayList<>(),labels=new ArrayList<>();ids.add("None");labels.add("No reference");for(int i=0;i<inputs.size();i++){ids.add(inputs.get(i).toString());labels.add("Image "+(i+1));}for(Entry e:library){ids.add(e.id);labels.add("Library: "+e.tag+" "+e.id.substring(0,4));}Spinner ref=spinner(labels.toArray(new String[0]),ids.indexOf(a.ref));body.addView(ref);ref.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){a.ref=ids.get(pos);}public void onNothingSelected(AdapterView<?> p){}});
   btn(body,"Remove skeleton "+a.id,()->{actors.remove(a);show(2);});}
  btn(body,"Render pose map to editor",()->{Bitmap b=Bitmap.createBitmap(1024,1024,Bitmap.Config.ARGB_8888);drawPoses(new Canvas(b),1024,1024);result=b;show(0);});
 }
 final int[][] edges={{0,1},{1,2},{1,3},{2,4},{3,5},{4,6},{5,7},{1,8},{8,9},{8,10},{9,11},{10,12},{11,13},{12,14}};
 final int[] colors={0xff68aaff,0xffed86df,0xff67e8b0,0xffffbf69,0xffb7a0ff,0xffff8c8c};
 void drawPoses(Canvas c,float w,float h){c.drawColor(0xff202235);Paint p=new Paint(3);p.setStrokeWidth(Math.max(2,w/180));float col=w/Math.max(1,actors.size());for(int i=0;i<actors.size();i++){Actor a=actors.get(i);p.setColor(colors[(a.id-1)%colors.length]);for(int[] e:edges){float[] j=a.joints[e[0]],k=a.joints[e[1]];c.drawLine((i+j[0])*col,j[1]*h,(i+k[0])*col,k[1]*h,p);}for(float[] j:a.joints)c.drawCircle((i+j[0])*col,j[1]*h,Math.max(3,w/100),p);p.setTextSize(Math.max(10,w/45));c.drawText("#"+a.id+" "+a.gender,i*col+4,h*.055f,p);}}
 class PoseView extends View {Actor selected;int joint=-1;PoseView(){super(MainActivity.this);}protected void onDraw(Canvas c){drawPoses(c,getWidth(),getHeight());}public boolean onTouchEvent(android.view.MotionEvent e){if(actors.isEmpty())return false;float col=getWidth()/(float)actors.size();if(e.getAction()==MotionEvent.ACTION_DOWN){float best=dp(30)*dp(30);selected=null;joint=-1;for(int i=0;i<actors.size();i++){Actor a=actors.get(i);for(int j=0;j<a.joints.length;j++){float dx=e.getX()-(i+a.joints[j][0])*col,dy=e.getY()-a.joints[j][1]*getHeight();float dist=dx*dx+dy*dy;if(dist<best){best=dist;selected=a;joint=j;}}}if(selected!=null)getParent().requestDisallowInterceptTouchEvent(true);return selected!=null;}if(selected!=null&&joint>=0){if(e.getAction()==MotionEvent.ACTION_MOVE){int i=actors.indexOf(selected);selected.joints[joint][0]=Math.max(.02f,Math.min(.98f,e.getX()/col-i));selected.joints[joint][1]=Math.max(.07f,Math.min(.98f,e.getY()/getHeight()));invalidate();}if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){getParent().requestDisallowInterceptTouchEvent(false);selected=null;joint=-1;}return true;}return false;}}
}
