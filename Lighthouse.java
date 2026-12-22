import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.swing.*;
import javax.sound.sampled.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

public class Lighthouse extends JPanel {
    static final int W=1200,H=780;
    static final String[] words=("BOAT ANCHOR COMPASS CORAL OCEAN DOLPHIN SEAGULL CAPTAIN HARBOR ISLAND SAILOR WHALE TURTLE LIGHTHOUSE REEF STARFISH CRAB WAVE STORM SHARK SHELL MERMAID PIRATE BREEZE KAYAK SUBMARINE SEAL PADDLE TREASURE OCTOPUS JELLYFISH LAGOON").split(" ");
    String word="",used="",hover="",voice="",effect="";
    int lives,wins,round;
    boolean mute;
    double time,angle=.22,goal=.22,progress;
    long start=System.nanoTime();
    BufferedImage cover;
    Graphics2D g;
    Map<String,Rectangle> buttons=new LinkedHashMap<>();
    Map<String,Clip> sounds=new HashMap<>();
    Lighthouse() throws Exception {
        ImageIO.setUseCache(false);
        coast=ImageIO.read(getClass().getResource("/assets/coast.png"));
        cover=ImageIO.read(getClass().getResource("/assets/title.png"));
        setPreferredSize(new Dimension(W,H));
        MouseAdapter mouse=new MouseAdapter(){
            String hit(MouseEvent e){
                Point p=new Point(e.getX()*W/getWidth(),e.getY()*H/getHeight());
                for(var b:buttons.entrySet()) if(b.getValue().contains(p))return b.getKey();
                return "";
            }
            public void mouseMoved(MouseEvent e){
                hover=hit(e);
                setCursor(Cursor.getPredefinedCursor(hover.isEmpty()?0:12));
            }
            public void mousePressed(MouseEvent e){act(hit(e));}
        };
        addMouseListener(mouse); addMouseMotionListener(mouse);
        setFocusable(true);
        addKeyListener(new KeyAdapter(){
            public void keyPressed(KeyEvent e){
                switch(e.getKeyCode()){
                    case 10,32 -> act("play");
                    case 37 -> act("<");
                    case 39 -> act(">");
                    case 113 -> act("audio");
                    default -> act((""+e.getKeyChar()).toUpperCase(Locale.ROOT));
                }
            }
        });
    }
    static AudioInputStream audioFile(String id) throws Exception {
        var root=java.nio.file.Path.of(Lighthouse.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var dir=(root.toFile().isDirectory()?root:root.getParent()).resolve("audio");
        var wav=dir.resolve(id+".wav").toFile();
        if(wav.isFile())return AudioSystem.getAudioInputStream(wav);
        java.nio.file.Path mp3=dir.resolve(id+".mp3");
        if(java.nio.file.Files.isRegularFile(mp3)){
            var proc=new ProcessBuilder("ffmpeg","-nostdin","-loglevel","error","-i",mp3.toString(),
                "-ac","1","-ar","22050","-f","s16le","pipe:1").redirectError(ProcessBuilder.Redirect.INHERIT).start();
            byte[] pcm;
            try(var stream=proc.getInputStream()){pcm=stream.readAllBytes();}
            if(proc.waitFor()!=0)throw new java.io.IOException(mp3.toString());
            return new AudioInputStream(new java.io.ByteArrayInputStream(pcm),
                new AudioFormat(22050,16,1,true,false),pcm.length/2);
        }
        double seconds=switch(id){
            case "intro","win","lose","victory","defeat" -> 1.2;
            case "music" -> 2.0;
            case "good","chime" -> .45;
            default -> .55;
        };
        double[] notes=switch(id){
            case "intro" -> new double[]{261.63,329.63,392.00};
            case "music" -> new double[]{220.00,261.63,329.63};
            case "good","chime","win","victory" -> new double[]{392.00,523.25,659.25};
            case "bad","miss","lose","defeat" -> new double[]{220.00,196.00,174.61};
            default -> new double[]{330.00};
        };
        int rate=22050,samples=(int)(seconds*rate);
        byte[] pcm=new byte[samples*2];
        for(int i=0;i<samples;i++){
            double t=(double)i/rate;
            double envelope=min(1,t/.025)*min(1,(seconds-t)/.12);
            double note=notes[Math.min(notes.length-1,(int)(t/(seconds/notes.length)))];
            double sample=sin(2*PI*note*t)*envelope*.28;
            if(id.equals("music"))sample=(sin(2*PI*note*t)+.35*sin(2*PI*note/2*t))*envelope*.12;
            short value=(short)(sample*32767);
            pcm[i*2]=(byte)(value&255);pcm[i*2+1]=(byte)((value>>8)&255);
        }
        return new AudioInputStream(new java.io.ByteArrayInputStream(pcm),
            new AudioFormat(rate,16,1,true,false),samples);
    }
    void loadAudio(){
        for(String name:"intro music good bad win lose chime miss victory defeat".split(" ")){
            try(var in=audioFile(name)){
                Clip c=AudioSystem.getClip(); c.open(in);
                if(c.isControlSupported(FloatControl.Type.MASTER_GAIN))
                    ((FloatControl)c.getControl(FloatControl.Type.MASTER_GAIN)).setValue(name.equals("music")?-19:name.matches("chime|miss|victory|defeat")?-13:0);
                SwingUtilities.invokeLater(()->{
                    sounds.put(name,c);
                    if(name.equals("music") || name.equals("intro")&&round==0) play(name);
                });
            }catch(Exception ignored){}
        }
    }
    void stop(String id){Clip c=sounds.get(id);if(c!=null)c.stop();}
    void play(String id){
        Clip c=sounds.get(id);
        if(c==null||mute)return;
        c.stop();c.setFramePosition(0);
        if(id.equals("music"))c.loop(-1);else c.start();
    }
    boolean won(){return !word.isEmpty()&&word.chars().allMatch(c->used.indexOf(c)>=0);}
    boolean over(){return lives==0||won();}
    void act(String key){
        if(key.equals("audio")){
            mute=!mute;
            if(mute)sounds.values().forEach(Clip::stop);else play("music");
        }else if(key.equals("<")||key.equals(">")){
            goal=max(-.68,min(.68,goal+(key.equals("<")?-.16:.16)));
        }else if(key.equals("play")&&over()){
            stop(voice);stop(effect);
            String old=word;
            do word=words[(int)(random()*words.length)];while(word.equals(old));
            Arrays.fill(onset,0);lives=6;used="";round++;progress=0;
        }else if(!over()&&key.matches("[A-Z]")&&!used.contains(key)){
            used+=key;
            boolean ok=word.contains(key);
            if(!ok){lives--;onset[6-lives]=time;}
            if(won())wins++;
            stop("intro");stop(voice);stop(effect);
            voice=won()?"win":over()?"lose":ok?"good":"bad";
            effect=won()?"victory":over()?"defeat":ok?"chime":"miss";
            play(effect);play(voice);
        }
    }
    void color(int c){g.setColor(new Color(c));}
    void label(String s,int x,int y,int size,int c){
        color(c);g.setFont(new Font("SansSerif",Font.BOLD,size));
        g.drawString(s,x-g.getFontMetrics().stringWidth(s)/2,y+(int)(size*.35));
    }
    void button(String id,String s,int x,int y,int w,int h,boolean gold){
        buttons.put(id,new Rectangle(x,y,w,h));
        color(hover.equals(id)?0x72e3de:gold?0xffcc75:0x193445);
        g.fillRoundRect(x,y,w,h,16,16);
        label(s,x+w/2,y+h/2,s.length()==1?25:17,gold||hover.equals(id)?0x081d2e:0xf4f7f9);
    }
    // Perspective projection from an orbiting camera, elevated above the sea.
    record Face(double depth,Polygon shape,Color paint){}
    ArrayList<Face> faces=new ArrayList<>();
    BufferedImage coast;
    double boatX,boatY,heel,pitch,scale;
    double[] project(double x,double y,double z){
        double a=x*cos(pitch)-y*sin(pitch), b=y*cos(pitch)+x*sin(pitch);
        double h=b*cos(heel)-z*sin(heel), w=z*cos(heel)+b*sin(heel);
        double d=19-w*cos(angle)-a*sin(angle);
        double k=scale*19/d;
        return new double[]{boatX+k*(a*cos(angle)-w*sin(angle)),boatY+k*((19-d)*.126-h),d};
    }
    void face(int rgb,double shade,double[]... pts){
        Polygon p=new Polygon(); double depth=0;
        for(double[] v:pts){
            double[] q=project(v[0],v[1],v[2]);
            p.addPoint((int)round(q[0]),(int)round(q[1]));depth+=q[2];
        }
        Color c=new Color(rgb);
        faces.add(new Face(depth/pts.length,p,new Color((int)(c.getRed()*shade),(int)(c.getGreen()*shade),(int)(c.getBlue()*shade))));
    }
    double[] point(double x,double y,double z){return new double[]{x,y,z};}
    void ring(double x,double z,double y,double h,double a,double b,int n,int rgb){
        for(int i=0;i<n;i++){
            double u=2*PI*i/n,v=u+2*PI/n;
            var l=point(x+b*cos(u),y+h,z+b*sin(u));
            var r=point(x+b*cos(v),y+h,z+b*sin(v));
            face(rgb,.73+.25*cos(u-2),point(x+a*cos(u),y,z+a*sin(u)),point(x+a*cos(v),y,z+a*sin(v)),r,l);
            if(b>0&&(n!=16||y==4.78))face(rgb,1,l,r,point(x,y+h,z));
        }
    }
    void flush(){
        faces.sort(Comparator.comparingDouble(Face::depth).reversed());
        for(Face f:faces){g.setColor(f.paint);g.fill(f.shape);g.draw(f.shape);}
        faces.clear();
    }
    double wave(double x,double z){return .11*sin(x*1.6+time*2+z)+.065*cos(z*3-time);}
    void glow(int x,int y,int r){
        g.setPaint(new RadialGradientPaint(x,y,r,new float[]{0,1},new Color[]{new Color(255,200,91,170),new Color(255,171,47,0)}));
        g.fillOval(x-r,y-r,2*r,2*r);
    }
    void cable(double[] p,double[] q,int c,float width){
        var a=project(p[0],p[1],p[2]);var b=project(q[0],q[1],q[2]);
        g.setStroke(new BasicStroke(width));color(c);
        g.drawLine((int)a[0],(int)a[1],(int)b[0],(int)b[1]);
        g.setStroke(new BasicStroke(1));
    }
    double[] plank(double t,double h,int side){
        double width=1-t*t;
        return point(t*(1.53+.42*h),.72*h+.23*t*t-.12,side*width*(.34+.34*h));
    }
    double[] canvas(double u,double v,int side){
        double span=side<0?1.65:1.42;
        double x=side*(.075+span*u*(1-v));
        double y=.99+v*(side<0?2.89:2.48)+.09*u;
        double z=sin(PI*u)*(1-v)*(.43+.055*sin(3*time+5*v))+.22*u;
        return point(x,y,z);
    }
    void ship(){
        for(int s:new int[]{-1,1}){
            for(int i=0;i<24;i++){
                double t=i/12.-1,r=t+1./12;
                for(int j=0;j<7;j++){
                    double h=j/7.,k=(j+1)/7.;
                    int paint=new int[]{0x482621,0x743d30,0x925038,0xb06943,0x945437,0x203749,0xffcf89}[j];
                    face(paint,.48+.41*(1-t*t)-.1*t,plank(t,h,s),plank(r,h,s),plank(r,k,s),plank(t,k,s));
                }
                face(0x49342a,.8,plank(t,1,s),plank(r,1,s),plank(r,1,-s),plank(t,1,-s));
            }
            for(int i=0;i<16;i++)for(int j=0;j<12;j++){
                double u=i/16.,v=j/12.,a=u+.0625,b=v+1./12;
                face(s<0?0xffe6b7:0xe8dfc9,.66+.21*cos(PI*u)+.08*v,
                    canvas(u,v,s),canvas(a,v,s),canvas(a,b,s),canvas(u,b,s));
            }
        }
        ring(0,0,.6,3.58,.048,.025,8,0xb88b55);
        flush();
        for(int s:new int[]{-1,1}){
            cable(point(0,4,0),plank(s,1,s),0x342722,1);
            for(int i=1;i<12;i+=2)for(int j=0;j<16;j++)
                cable(canvas(j/16.,i/12.,s),canvas((j+1)/16.,i/12.,s),0x998465,.55f);
            for(int i=0;i<24;i++){
                double t=i/12.-1;
                cable(plank(t,1,1),plank(t+1./12,1,1),0xedbb79,1.4f);
            }
        }
        face(0xcc442e,1,point(0,4.18,0),point(.63,4+.06*sin(5*time),.14),point(0,3.92,0));
        flush();
        var p=project(-1.23,1,.12);int x=(int)p[0],y=(int)p[1];
        cable(point(-1.23,.66,.12),point(-1.23,1.14,.12),0x211d16,2);
        if(lives>0){glow(x,y,34);color(0xfff6bb);g.fillRoundRect(x-3,y-5,7,10,4,4);}
    }
    final String[] weather={"Open sea","Reefs","Rain","Lightning","Gale winds","Rough sea","Shipwreck"};
    double[] onset=new double[7];
    int stage(){return won()?0:6-lives;}
    double age(int n){return max(0,time-onset[n]);}
    double rise(int n){return stage()<n?0:min(1,age(n)*1.35);}
    double swell(double x,double z){
        double a=.023*x+z*.065-2.1*time;
        return (4+stage()*.8+9*rise(5))*(sin(a)+.42*sin(.039*x-z*.079+time*2.7)+.18*sin(3*a+.8));
    }
    // Each strip is a continuous wave profile. Its front edge masks the waterline.
    void surf(double z,double height,int opacity){
        var path=new java.awt.geom.Path2D.Double();
        path.moveTo(-5,490);
        Random foam=new Random((int)z);
        for(int x=-5;x<=1210;x+=3){
            double y=z+height*swell(x,z)+1.2*sin(.25*x+time*4+z);
            path.lineTo(x,y);
        }
        path.lineTo(1210,490);
        g.setPaint(new GradientPaint(0,(float)(z-10),new Color(38,113,132,opacity),
            0,(float)(z+27),new Color(0,17,32,opacity/4)));
        g.fill(path);
        g.setColor(new Color(141,206,217,opacity/2));g.draw(path);
        for(int i=0;i<370;i++){
            int x=(int)((foam.nextDouble()*1200+time*30)%1200);
            double h=swell(x,z);
            if(h>0)continue;
            int y=(int)(z+height*h+foam.nextGaussian()*2);
            g.setColor(new Color(203,233,238,foam.nextInt(opacity)));
            g.fillOval(x,y,2+foam.nextInt(9),1+foam.nextInt(3));
        }
    }
    void rocks(int cx,int base,int size){
        Random r=new Random(cx);
        for(int j=-1;j<=1;j++){
            int x=cx+j*size/2,h=(int)(size*rise(1)*(j==0?1:.55)),w=size/2;
            int y=base-h;
            Polygon p=new Polygon(new int[]{x-w,x-w/2,x-w/3,x+3,x+w/2,x+w},
                new int[]{base,y+h/3,y+h/4,y,y+h/3,base},6);
            g.setPaint(new GradientPaint(x,y,new Color(69,88,99),x,base,new Color(4,12,20)));
            g.fill(p);
            color(0x0b1521);g.fillPolygon(new int[]{x+3,x+w/2,x+w,x},new int[]{y,y+h/3,base,base},4);
            g.setColor(new Color(166,194,203,152));g.drawLine(x-w/3,y+h/4,x+3,y);
            for(int i=0;i<58;i++){
                double a=(time*1.5+r.nextDouble())%1;
                g.setColor(new Color(198,231,239,(int)(145*(1-a))));
                g.fillOval(x+r.nextInt(size)-w,base-(int)(sin(a*PI)*r.nextDouble()*15),5,2);
            }
        }
    }
    void lightning(){
        double pulse=age(3)%4.7;
        if(stage()<3||pulse>.85)return;
        Random r=new Random(55+(int)(age(3)/4.7));
        int x=510+r.nextInt(370);
        float alpha=(float)(1-pulse/.85);
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        g.setPaint(new RadialGradientPaint(x,85,300,new float[]{0,1},
            new Color[]{new Color(172,196,255,139),new Color(69,107,220,0)}));
        g.fillRect(0,0,W,400);
        for(int y=0;y<290;y+=10){
            int nx=x+r.nextInt(45)-20;
            for(int w:new int[]{14,6,2}){
                g.setColor(new Color(183,223,255,w==2?255:w==6?99:38));
                g.setStroke(new BasicStroke(w,1,1));g.drawLine(x,y,nx,y+10);
            }
            g.setStroke(new BasicStroke(1));
            if(r.nextInt(6)==0){
                int bx=x;
                for(int k=0;k<8;k++){
                    int end=bx-r.nextInt(24)+5;
                    g.drawLine(bx,y+k*7,end,y+k*7+7);bx=end;
                }
            }
            x=nx;
        }
        g.setComposite(AlphaComposite.SrcOver);
    }
    void rain(){
        if(stage()<2)return;
        Random r=new Random(422);
        double wind=.21+rise(4)*(.66+.21*sin(3*time));
        for(int i=0;i<260+stage()*75;i++){
            double v=360+r.nextInt(520);
            int x=(int)((r.nextDouble()*1260-time*v*(stage()>=4?.85:.21))%1260+1260)%1260-15;
            int y=(int)((r.nextDouble()*490+time*v)%490)-25;
            int len=(int)(v*.026);
            g.setColor(new Color(203,224,255,25+r.nextInt(70)));
            g.drawLine(x,y,x-(int)(len*wind),y+len);
        }
    }
    void scene(){
        g.setClip(0,0,W,441);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(coast,0,0,W,441,null);
        g.setColor(new Color(5,13,34,stage()*17));g.fillRect(0,0,W,441);
        lightning();
        g.clipRect(455,285,745,156);
        for(int z=294;z<=338;z+=12)surf(z,.36,80);
        g.setClip(0,0,W,441);
        if(stage()>0){rocks(1080,348,64);rocks(400,389,49);}
        int lx=347,ly=58;
        if(lives>0){
            double sweep=cos(time*.56);
            int end=lx+(int)(940*sweep);
            g.setPaint(new GradientPaint(lx,ly,new Color(255,212,142,88),end+1,ly+70,new Color(255,209,134,0)));
            g.fillPolygon(new int[]{lx,end,end,lx},new int[]{ly-6,ly-45,ly+167,ly+6},4);
            glow(lx,ly,48+(int)(progress*86));
        }
        boatX=894-438*progress+4*sin(time);
        double line=367-52*progress;
        double sink=stage()==6?min(1,age(6)/2.6):0;
        boatY=line+swell(boatX,line)+sink*260;
        scale=51-18*progress;pitch=.056*sin(time*2.1)+.026*cos(time*3.7);heel=.12*cos(time*1.7);
        pitch+=.14*rise(4)*sin(time*3)+sink*.9;
        heel+=.25*rise(4)*cos(time*2);
        Random rnd=new Random(66);
        int x=(int)boatX,y=(int)boatY;
        g.setColor(new Color(1,11,18,140));g.fillOval(x-(int)(2*scale),y-8,(int)(scale*4),20);
        for(int i=0;i<1050;i++){
            double t=rnd.nextDouble()*6.28;
            int a=rnd.nextInt(W),b=306+rnd.nextInt(136);
            g.setColor(new Color(174,222,250,(int)(32+32*sin(t+time*3))));
            g.fillOval(a+(int)(5*cos(time+t)),b+(int)(3*sin(time*2+t)),2+rnd.nextInt(14),1);
        }
        if(sink<1){
            for(int i=0;i<85;i++){
                int j=rnd.nextInt(76);
                g.setColor(new Color(255,176,78,rnd.nextInt(115)));
                g.fillOval(x-(int)scale+rnd.nextInt(28)-14+(int)(9*sin(time*3+j)),y+j,rnd.nextInt(15)+1,2);
            }
            g.clipRect(0,0,W,(int)(line+swell(boatX,line)+10));
            ship();
            g.setClip(0,0,W,441);
            for(int i=0;i<170;i++){
                double u=rnd.nextDouble()*2-1;
                int b=(int)(y+4-11*u*u+3*sin(9*u+time*3));
                g.setColor(new Color(186,226,237,rnd.nextInt(130)));
                g.fillOval((int)(x+scale*1.72*u),b+rnd.nextInt(7),rnd.nextInt(10)+1,2);
            }
        }
        for(int z=379;z<462;z+=23)surf(z,1,stage()>=5?198:104);
        rain();
        g.setPaint(new GradientPaint(0,0,new Color(2,11,24,164),0,82,new Color(2,11,24,0)));
        g.fillRect(0,0,W,82);
        g.setClip(null);
    }
    protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        g=(Graphics2D)graphics.create();
        g.scale(getWidth()/(double)W,getHeight()/(double)H);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        buttons.clear();
        color(0x081825);g.fillRect(0,0,W,H);
        if(round==0){
            g.drawImage(cover,0,0,W,675,null);
            g.setPaint(new GradientPaint(0,380,new Color(9,28,45,0),0,670,new Color(0x081825)));
            g.fillRect(0,380,W,300);
            label("Lighthouse Letters",600,551,64,0xffdb94);
            label("Find the English word before the six lights go out.",600,614,23,0xffffff);
            button("play","Start    /    Enter",450,666,300,62,true);
        }else{
            scene();
            label("Lighthouse Letters",157,34,25,0xffdc96);
            label("Wins   "+wins,1140,34,18,0xffffff);
            button("<","‹",24,369,46,46,false);button(">","›",83,369,46,46,false);
            for(int i=0;i<6;i++){
                int x=980+i*33;
                color(0x14283a);g.fillRoundRect(x-11,380,23,32,8,8);
                if(i<lives)glow(x,396,28);
                color(i<lives?0xffdb82:0x506273);g.fillRoundRect(x-7,386,15,20,5,5);
            }
            label(over()?won()?"You saved the boat!":"The boat was lost. The word was": "Round "+round+"    /    "+weather[stage()]+"    /    "+lives+" of 6 lights",600,468,19,0x7adad7);
            for(int i=0;i<word.length();i++){
                char ch=word.charAt(i);int x=600+(2*i-word.length()+1)*29;
                if(over()||used.indexOf(ch)>=0)label(""+ch,x,518,39,used.indexOf(ch)>=0?0xffda8c:0xff8e85);
                color(0x59798b);g.fillRoundRect(x-22,546,44,4,4,4);
            }
            if(over())button("play","New Round    /    Enter",450,620,300,62,true);
            else{
                int y=573;
                for(String row:new String[]{"QWERTYUIOP","ASDFGHJKL","ZXCVBNM"}){
                    int x=600-row.length()*36;
                    for(String k:row.split("")){
                        if(!used.contains(k))button(k,k,x,y,63,53,false);
                        else label(k,x+31,y+26,23,word.contains(k)?0x72d9bd:0xeb887e);
                        x+=72;
                    }
                    y+=64;
                }
            }
        }
        button("audio",mute?"Sound OFF":"Sound ON",1048,80,140,41,false);
        g.dispose();
    }
    void tick(){
        time=(System.nanoTime()-start)/1e9;
        angle+=(goal-angle)*.1;
        if(round>0)progress+=((double)word.chars().filter(c->used.indexOf(c)>=0).count()/word.length()-progress)*.07;
        repaint();
    }
    public static void main(String[] args)throws Exception{
        Lighthouse game=new Lighthouse();
        if(args.length>0&&args[0].equals("--test")){
            game.setSize(W,H);
            game.act("play");game.word="REEF";game.act("E");game.act("X");game.act("X");
            assert game.lives==5;
            game.tick();game.time=.6;
            BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
            game.paint(img.createGraphics());ImageIO.write(img,"png",new java.io.File("preview.png"));
            game.act("R");game.act("F");assert game.won()&&game.wins==1;
            game.act("play");game.word="BOAT";
            for(String s:"CDEFGH".split(""))game.act(s);
            assert game.over()&&!game.won()&&game.lives==0;
            game.act("play");assert game.lives==6&&game.used.isEmpty();
            System.out.println("OK");return;
        }
        SwingUtilities.invokeLater(()->{
            JFrame f=new JFrame("Lighthouse Letters");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setContentPane(game);f.pack();
            Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            double scale=min(1,min(screen.width/1240.,screen.height/850.));
            f.setSize((int)(W*scale),(int)(H*scale)+35);
            f.setLocationRelativeTo(null);f.setVisible(true);game.requestFocusInWindow();
            new javax.swing.Timer(33,e->game.tick()).start();
            new Thread(game::loadAudio).start();
        });
    }
}
