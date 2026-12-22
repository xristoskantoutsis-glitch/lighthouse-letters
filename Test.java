import java.awt.image.*;
import javax.imageio.*;
import java.io.*;
class Test {
 public static void main(String[] args)throws Exception{
    Lighthouse p=new Lighthouse();p.setSize(1200,780);p.act("play");p.word="BOAT";
    BufferedImage img=new BufferedImage(1200,780,1);
    for(int n=0;n<=6;n++){
        if(n>0){String k="CDEFGH".substring(n-1,n);p.act(k);p.act(k);}
        assert p.stage()==n;
        p.time+=n==3?.12:1;
        var g=img.createGraphics();p.paint(g);g.dispose();
        ImageIO.write(img,"png",new File("stage"+n+".png"));
    }
    p.act("play");assert p.stage()==0;
    System.out.println("Stages OK");
 }
}
