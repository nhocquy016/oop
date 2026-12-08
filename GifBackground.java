package game.ui;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.metadata.IIOMetadata;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import org.w3c.dom.*;

/** Decodes full composited GIF frames so rendering works even in offscreen tests. */
final class GifBackground {
    private final java.util.List<BufferedImage> frames=new ArrayList<>();
    private final java.util.List<Integer> deadlines=new ArrayList<>();
    private int length;
    GifBackground(){
        try(InputStream raw=GifBackground.class.getResourceAsStream("/ui/background.gif");ImageInputStream in=ImageIO.createImageInputStream(raw)){
            ImageReader reader=ImageIO.getImageReadersByFormatName("gif").next();
            try{reader.setInput(in);int n=reader.getNumImages(true);Node stream=reader.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0");Node logical=child(stream,"LogicalScreenDescriptor");int w=num(logical,"logicalScreenWidth",640),h=num(logical,"logicalScreenHeight",360);BufferedImage canvas=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
                for(int i=0;i<n;i++){IIOMetadata md=reader.getImageMetadata(i);Node root=md.getAsTree("javax_imageio_gif_image_1.0");Node desc=child(root,"ImageDescriptor"),control=child(root,"GraphicControlExtension");int x=num(desc,"imageLeftPosition",0),y=num(desc,"imageTopPosition",0);BufferedImage before=copy(canvas),frame=reader.read(i);Graphics2D g=canvas.createGraphics();g.drawImage(frame,x,y,null);g.dispose();frames.add(copy(canvas));length+=Math.max(20,num(control,"delayTime",10)*10);deadlines.add(length);String disposal=attr(control,"disposalMethod","");if(disposal.equals("restoreToPrevious"))canvas=before;else if(disposal.equals("restoreToBackgroundColor")){g=canvas.createGraphics();g.setComposite(AlphaComposite.Clear);g.fillRect(x,y,frame.getWidth(),frame.getHeight());g.dispose();}}
            }finally{reader.dispose();}
        }catch(Exception ex){frames.clear();deadlines.clear();try(InputStream in=GifBackground.class.getResourceAsStream("/ui/background_source.png")){frames.add(ImageIO.read(in));deadlines.add(1000);length=1000;}catch(Exception e){throw new IllegalStateException("Cannot load background",e);}}
    }
    int count(){return frames.size();}
    BufferedImage first(){return frames.get(0);}
    BufferedImage current(){int t=(int)((System.nanoTime()/1_000_000L)%length);int i=Collections.binarySearch(deadlines,t+1);return frames.get(i<0?-i-1:i);}
    private static Node child(Node root,String name){if(root!=null)for(Node n=root.getFirstChild();n!=null;n=n.getNextSibling())if(n.getNodeName().equals(name))return n;return null;}
    private static String attr(Node n,String key,String def){if(n==null||n.getAttributes()==null)return def;Node a=n.getAttributes().getNamedItem(key);return a==null?def:a.getNodeValue();}
    private static int num(Node n,String key,int def){try{return Integer.parseInt(attr(n,key,Integer.toString(def)));}catch(Exception e){return def;}}
    private static BufferedImage copy(BufferedImage src){BufferedImage b=new BufferedImage(src.getWidth(),src.getHeight(),BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();g.drawImage(src,0,0,null);g.dispose();return b;}
}
