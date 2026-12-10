package game.ui;
import java.awt.*;
import java.util.*;
final class Pixel {
    private static final Map<Character,int[]> FONT=new HashMap<>();
    static {
        String[] rows={"A:14,17,17,31,17,17,17","B:30,17,17,30,17,17,30","C:15,16,16,16,16,16,15","D:30,17,17,17,17,17,30","E:31,16,16,30,16,16,31","F:31,16,16,30,16,16,16","G:15,16,16,19,17,17,15","H:17,17,17,31,17,17,17","I:31,4,4,4,4,4,31","J:7,2,2,2,18,18,12","K:17,18,20,24,20,18,17","L:16,16,16,16,16,16,31","M:17,27,21,21,17,17,17","N:17,25,21,19,17,17,17","O:14,17,17,17,17,17,14","P:30,17,17,30,16,16,16","Q:14,17,17,17,21,18,13","R:30,17,17,30,20,18,17","S:15,16,16,14,1,1,30","T:31,4,4,4,4,4,4","U:17,17,17,17,17,17,14","V:17,17,17,17,17,10,4","W:17,17,17,21,21,27,17","X:17,17,10,4,10,17,17","Y:17,17,10,4,4,4,4","Z:31,1,2,4,8,16,31","0:14,17,19,21,25,17,14","1:4,12,4,4,4,4,14","2:14,17,1,2,4,8,31","3:30,1,1,14,1,1,30","4:2,6,10,18,31,2,2","5:31,16,16,30,1,1,30","6:14,16,16,30,17,17,14","7:31,1,2,4,8,8,8","8:14,17,17,14,17,17,14","9:14,17,17,15,1,1,14","-:0,0,0,31,0,0,0",".:0,0,0,0,0,12,12","/:1,1,2,4,8,16,16","<:2,4,8,16,8,4,2",">:8,4,2,1,2,4,8","+:0,4,4,31,4,4,0","?:14,17,1,2,4,0,4","::0,12,12,0,12,12,0"};
        for(String row:rows){String[] nums=row.substring(2).split(",");int[] a=new int[7];for(int i=0;i<7;i++)a[i]=Integer.parseInt(nums[i]);FONT.put(row.charAt(0),a);}
    }
    static int width(String s,int p){return Math.max(0,(s.length()*6-1)*p);}
    static void draw(Graphics2D g,String s,int x,int y,int p,Color color){g.setColor(color);for(char c:s.toUpperCase(Locale.ROOT).toCharArray()){int[] a=FONT.get(c);if(a!=null)for(int j=0;j<7;j++)for(int i=0;i<5;i++)if((a[j]&(1<<(4-i)))!=0)g.fillRect(x+i*p,y+j*p,p,p);x+=6*p;}}
    static void center(Graphics2D g,String s,int x,int y,int p,Color c){draw(g,s,x-width(s,p)/2,y,p,c);}
}
