package com.multimage.editor;

import android.graphics.*;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.SegmentationMask;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;
import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

final class OfflineEditor {
 enum Op { REMOVE, BLUR, REPLACE, GRAY, BRIGHT, DARK, WARM, COOL, CONTRAST, FLIP, ROTATE }
 static final String HELP="Remove background\nBlur background\nReplace background with image 2\nMake it black and white\nMake it brighter\nMake it darker\nMake it warmer\nMake it cooler\nIncrease contrast\nFlip horizontally\nRotate 90 degrees\n\nOne command at a time. Portrait segmentation is AI-based; other edits use local image processing. No arbitrary generative editing.";
 static Op parse(String text){
  String s=text.toLowerCase(Locale.ROOT).trim().replaceAll("[.!?]+$","").replaceAll("\\s+"," ");
  switch(s){
   case "remove background":case "remove the background":case "transparent background":return Op.REMOVE;
   case "blur background":case "blur the background":return Op.BLUR;
   case "replace background with image 2":case "replace the background with image 2":return Op.REPLACE;
   case "grayscale":case "black and white":case "make it black and white":return Op.GRAY;
   case "brighten":case "make it brighter":return Op.BRIGHT;
   case "darken":case "make it darker":return Op.DARK;
   case "warm":case "make it warmer":return Op.WARM;
   case "cool":case "make it cooler":return Op.COOL;
   case "increase contrast":return Op.CONTRAST;
   case "flip horizontally":return Op.FLIP;
   case "rotate 90 degrees":return Op.ROTATE;
   default:return null;
  }
 }
 static Bitmap apply(Bitmap source,Bitmap bg,Op op)throws Exception{
  int w=source.getWidth(),h=source.getHeight();
  if(op==Op.FLIP||op==Op.ROTATE){
   Matrix m=new Matrix();if(op==Op.FLIP)m.setScale(-1,1);else m.setRotate(90);
   return Bitmap.createBitmap(source,0,0,w,h,m,true);
  }
  if(op==Op.REMOVE||op==Op.BLUR||op==Op.REPLACE)return segment(source,bg,op);
  ColorMatrix matrix=new ColorMatrix();
  switch(op){
   case GRAY:matrix.setSaturation(0);break;
   case BRIGHT:matrix.set(new float[]{1,0,0,0,28,0,1,0,0,28,0,0,1,0,28,0,0,0,1,0});break;
   case DARK:matrix.set(new float[]{1,0,0,0,-28,0,1,0,0,-28,0,0,1,0,-28,0,0,0,1,0});break;
   case WARM:matrix.setScale(1.09f,1.02f,.88f,1);break;
   case COOL:matrix.setScale(.89f,1.01f,1.10f,1);break;
   case CONTRAST:matrix.set(new float[]{1.25f,0,0,0,-32,0,1.25f,0,0,-32,0,0,1.25f,0,-32,0,0,0,1,0});break;
   default:throw new IllegalArgumentException("Unsupported operation");
  }
  Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Paint p=new Paint(3);p.setColorFilter(new ColorMatrixColorFilter(matrix));new Canvas(out).drawBitmap(source,0,0,p);return out;
 }
 static Bitmap segment(Bitmap source,Bitmap background,Op op)throws Exception{
  int w=source.getWidth(),h=source.getHeight();if(w<256||h<256)throw new IllegalArgumentException("Use an image at least 256 × 256 pixels");
  SelfieSegmenterOptions opts=new SelfieSegmenterOptions.Builder().setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).build();
  Segmenter detector=Segmentation.getClient(opts);Bitmap maskBitmap=null,layer=null;
  try{
   SegmentationMask mask=Tasks.await(detector.process(InputImage.fromBitmap(source,0)),60,TimeUnit.SECONDS);
   int mw=mask.getWidth(),mh=mask.getHeight();int[] alpha=new int[mw*mh];ByteBuffer buffer=mask.getBuffer();buffer.rewind();float sum=0;
   for(int i=0;i<alpha.length;i++){float f=Math.max(0,Math.min(1,buffer.getFloat()));sum+=f;alpha[i]=Math.round(f*255)<<24;}
   if(sum/alpha.length<.015f)throw new IllegalArgumentException("No clear person detected");
   maskBitmap=Bitmap.createBitmap(alpha,mw,mh,Bitmap.Config.ARGB_8888);
   layer=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas fg=new Canvas(layer);Paint p=new Paint(3);fg.drawBitmap(source,0,0,p);p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));fg.drawBitmap(maskBitmap,null,new Rect(0,0,w,h),p);p.setXfermode(null);
   Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(out);
   if(op==Op.BLUR){Bitmap small=Bitmap.createScaledBitmap(source,Math.max(1,w/28),Math.max(1,h/28),true);c.drawBitmap(small,null,new Rect(0,0,w,h),p);if(small!=source)small.recycle();}
   if(op==Op.REPLACE){if(background==null)throw new IllegalArgumentException("Background image required");float scale=Math.max(w/(float)background.getWidth(),h/(float)background.getHeight());float bw=background.getWidth()*scale,bh=background.getHeight()*scale;c.drawBitmap(background,null,new RectF((w-bw)/2,(h-bh)/2,(w+bw)/2,(h+bh)/2),p);}
   c.drawBitmap(layer,0,0,p);return out;
  }finally{detector.close();if(maskBitmap!=null)maskBitmap.recycle();if(layer!=null)layer.recycle();}
 }
}
