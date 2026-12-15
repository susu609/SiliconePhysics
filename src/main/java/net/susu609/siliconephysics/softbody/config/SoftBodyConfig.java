package net.susu609.siliconephysics.softbody.config;

import java.util.*;
import net.susu609.siliconephysics.softbody.core.*;
import net.susu609.siliconephysics.softbody.client.render.BreastModelBox;
import net.susu609.siliconephysics.softbody.geometry.AdaptiveChestProfile;
import net.susu609.siliconephysics.softbody.client.render.uv.ChestUVMapper;
import net.susu609.siliconephysics.softbody.simulation.HeavyChestMotion;
import net.susu609.siliconephysics.softbody.simulation.ChestJiggle;

/** A detached configuration snapshot. All UI values are integers in explicit display units. */
public final class SoftBodyConfig {
    public enum Tab { CHARACTER, SKIN, MORPH, BODY, JIGGLE, GENERAL, MATERIAL, GEOMETRY, MOTION, COLLISION, PERFORMANCE, DEBUG }
    public enum Option {
        ENABLED(Tab.GENERAL,"Enable physics",1), PLAYER(Tab.GENERAL,"Player soft-body",1),
        CHEST(Tab.GENERAL,"BreastModelBox",1), SKIN(Tab.GENERAL,"Skin overlay",1),
        HIDE_ARMOR(Tab.GENERAL,"Hide chest with armor",1),
        HELD_ITEMS(Tab.GENERAL,"Follow held items",1),
        DENSITY(Tab.MATERIAL,"Density","kg/m3",500,2000,50,1100),
        STRETCH(Tab.MATERIAL,"Stretch compliance","x1e-6",0,100,1,10),
        VOLUME(Tab.MATERIAL,"Volume compliance","x1e-9",0,100,1,10),
        POSE(Tab.MATERIAL,"Pose compliance","x1e-6",0,1000,10,200),
        ATTACHMENT(Tab.MATERIAL,"Surface attachment","x1e-9",0,100,1,10),
        JOINT(Tab.MATERIAL,"Joint surface compliance","x1e-9",0,100,1,0),
        FIRMNESS(Tab.MATERIAL,"Chest firmness","%",0,100,5,75),
        HEAVY_DAMPING(Tab.MATERIAL,"Chest damping","%",50,250,5,125),
        CHEST_STRETCH(Tab.MATERIAL,"Chest stretch softness","x",1,100,1,25),
        CHEST_POSE(Tab.MATERIAL,"Chest pose softness","x",1,100,1,50),
        CHEST_DAMPING(Tab.MATERIAL,"Chest damping","%",10,150,5,50),
        DAMPING(Tab.MATERIAL,"Damping","/s",0,250,5,70),
        NODE(Tab.GEOMETRY,"Node spacing","px",1,8,1,4),
        MESH(Tab.GEOMETRY,"Mesh spacing","px",1,4,1,2),
        ADAPTIVE_CHEST(Tab.BODY,"Adaptive chest",1),
        CHEST_SIZE(Tab.BODY,"V2 size","%",0,300,1,100),
        SIZE_PX(Tab.BODY,"Size","px",0,1400,25,400),
        WEDGE_CHEST(Tab.BODY,"Chest shape",1),
        WEDGE_ROOT_WIDTH(Tab.BODY,"Root width","%",10,50,1,22),
        WEDGE_ARM_CLEARANCE(Tab.BODY,"Arm clearance","%",0,60,5,25),
        AUTO_ASPECT(Tab.BODY,"Auto aspect ratio",1),
        ASPECT_RATIO(Tab.BODY,"Height / width","%",50,150,5,100),
        DEPTH_RATIO(Tab.BODY,"Depth ratio","%",10,100,5,80),
        INNER_THRESHOLD(Tab.BODY,"V2 threshold","%",80,200,5,100),
        THRESHOLD_PX(Tab.BODY,"Inner threshold","px",400,1200,25,800),
        INNER_GROWTH(Tab.BODY,"Inner growth","%",50,150,5,100),
        INNER_TILT(Tab.BODY,"Inner tilt","deg",200,700,25,575),
        OUTER_TILT(Tab.BODY,"Outer tilt","deg",0,450,25,200),
        EDGE_OVERLAP(Tab.BODY,"Edge overlap","%",10,70,5,25),
        OUTER_GAP(Tab.BODY,"Outer gap","px",0,100,5,25),
        INNER_GAP(Tab.BODY,"Inner gap","px",0,50,5,10),
        TEXTURE_MODE(Tab.BODY,"Texture mode","",0,4,1,4),
        UV_SOURCE_Y(Tab.BODY,"UV source Y","px",0,8,1,1),
        UV_SOURCE_HEIGHT(Tab.BODY,"UV source height","px",1,9,1,5),
        WIDTH(Tab.BODY,"Width","%",10,47,1,40),
        HEIGHT(Tab.BODY,"Height","%",10,88,1,34),
        DEPTH(Tab.BODY,"Depth","%",5,100,1,55),
        TOP(Tab.BODY,"Top offset","%",0,66,1,12),
        GAP(Tab.BODY,"Legacy center gap","%",0,20,1,6),
        FRONT(Tab.BODY,"Positive Z front",0),
        JIGGLE_ENABLED(Tab.JIGGLE,"Chest jiggle",1),
        JIGGLE_AMOUNT(Tab.JIGGLE,"Intensity","%",0,200,5,100),
        JIGGLE_FREQUENCY(Tab.JIGGLE,"Frequency","Hz",10,60,1,25),
        JIGGLE_DAMPING(Tab.JIGGLE,"Damping ratio","%",10,95,5,40),
        JIGGLE_LIMIT(Tab.JIGGLE,"Max target travel","px",25,500,25,200),
        JIGGLE_FOLLOW(Tab.JIGGLE,"Mesh follow strength","%",0,100,5,80),
        JIGGLE_LATERAL(Tab.JIGGLE,"Sideways","%",0,200,5,40),
        JIGGLE_VERTICAL(Tab.JIGGLE,"Vertical","%",0,200,5,100),
        JIGGLE_DEPTH(Tab.JIGGLE,"Forward / back","%",0,200,5,70),
        MOTION(Tab.MOTION,"Motion intensity","%",0,200,5,100),
        WEIGHT_RESPONSE(Tab.MOTION,"Weight response","%",0,200,5,100),
        BOUNCE_INTENSITY(Tab.MOTION,"Bounce intensity","%",0,100,5,35),
        CHEST_MOTION(Tab.MOTION,"Chest inertia","%",0,300,5,200),
        WALK(Tab.MOTION,"Chest walking response","%",0,300,5,100),
        ANIMATION(Tab.MOTION,"Animation response","%",0,300,5,150),
        ARM_TRANSFER(Tab.MOTION,"Arm motion transfer","%",0,100,5,35),
        TORSO_TRANSFER(Tab.MOTION,"Torso motion transfer","%",0,200,5,100),
        ANIM_SMOOTHING(Tab.MOTION,"Animation smoothing","ms",0,150,5,50),
        USE_RELEASE(Tab.MOTION,"Charged use end response","%",0,200,5,100),
        ANIM_MAX(Tab.MOTION,"Animation acceleration cap","b/s2",10,120,5,60),
        GRAVITY(Tab.MOTION,"Gravity","%",0,100,5,0),
        SELF_COLLISION(Tab.COLLISION,"Self-collision (experimental)",1),
        WORLD_COLLISION(Tab.COLLISION,"Block collision (experimental)",1),
        SWEPT_COLLISION(Tab.COLLISION,"Swept collision",1),
        CONTACT_FRICTION(Tab.COLLISION,"Contact friction","%",0,100,5,30),
        CONTACT_MARGIN(Tab.COLLISION,"Contact margin","px",0,25,1,5),
        CONTACT_LIMIT(Tab.COLLISION,"Contacts per pair","",4,32,4,16),
        HZ(Tab.PERFORMANCE,"Simulation frequency","Hz",30,240,30,120),
        ITERATIONS(Tab.PERFORMANCE,"Solver iterations","",1,16,1,4),
        SUBSTEPS(Tab.PERFORMANCE,"Max substeps","",1,16,1,8),
        AUTO_OPTIMIZE(Tab.PERFORMANCE,"Adaptive collision / XL mesh",1),
        MAX_NODES(Tab.PERFORMANCE,"Node budget","",128,1024,64,256),
        RESET(Tab.PERFORMANCE,"Teleport reset distance","blocks",1,16,1,3),
        METRICS(Tab.DEBUG,"Show solver metrics",1),
        WIREFRAME(Tab.DEBUG,"Render wireframe",0),
        NODES(Tab.DEBUG,"Show physics nodes",0),
        CONSTRAINTS(Tab.DEBUG,"Show stretch constraints",0),
        TARGETS(Tab.DEBUG,"Show pose targets",0);
        public final Tab tab;
        public final String label, unit;
        public final int min,max,step,initial;
        public final boolean toggle;
        Option(Tab tab,String label,int initial){this(tab,label,"",0,1,1,initial,true);}
        Option(Tab tab,String label,String unit,int min,int max,int step,int initial){
            this(tab,label,unit,min,max,step,initial,false);
        }
        Option(Tab tab,String label,String unit,int min,int max,int step,int initial,boolean toggle){
            this.tab=tab;this.label=label;this.unit=unit;this.min=min;this.max=max;this.step=step;this.initial=initial;this.toggle=toggle;
        }
        public String key(){return name().toLowerCase(Locale.ROOT);}
        public String display(int n){
            if(this==FRONT)return n==1?"+Z":"-Z";
            if(this==WEDGE_CHEST)return n==1?"Wedge":"Rect";
            if(toggle)return n==1?"ON":"OFF";
            if(this==TEXTURE_MODE)return switch(n){case 0->"Fixed";case 1->"Adaptive";case 2->"Expansion";case 3->"Anchored";case 4->"Segmented";default->throw new IllegalArgumentException("texture mode");};
            if(this==INNER_TILT||this==OUTER_TILT)return String.format(Locale.ROOT,"%.1f %s",n/10.0,unit);
            if(this==CONTACT_MARGIN||this==INNER_GAP||this==OUTER_GAP||this==SIZE_PX||this==THRESHOLD_PX)return String.format(Locale.ROOT,"%.2f %s",n/100.0,unit);
            if(this==JIGGLE_FREQUENCY)return String.format(Locale.ROOT,"%.1f %s",n/10.0,unit);
            if(this==JIGGLE_LIMIT)return String.format(Locale.ROOT,"%.2f %s",n/100.0,unit);
            if(this==DAMPING)return String.format(Locale.ROOT,"%.1f %s",n/10.0,unit);
            return n+(unit.isEmpty()?"":" "+unit);
        }
    }

    private final EnumMap<Option,Integer> values=new EnumMap<>(Option.class);
    public SoftBodyConfig(){for(var o:Option.values())values.put(o,o.initial);}
    public SoftBodyConfig(SoftBodyConfig other){values.putAll(other.values);}
    public int get(Option o){return values.get(o);}
    public boolean on(Option o){return get(o)!=0;}
    public int upper(Option o){
        return switch(o){
            case WIDTH -> Math.min(o.max,(100-get(Option.GAP))/2);
            case GAP -> Math.min(o.max,100-2*get(Option.WIDTH));
            case HEIGHT -> Math.min(o.max,100-get(Option.TOP));
            case UV_SOURCE_HEIGHT -> Math.min(o.max,9-get(Option.UV_SOURCE_Y));
            case INNER_GAP -> Math.min(o.max,get(Option.OUTER_GAP));
            case TOP -> Math.min(o.max,100-get(Option.HEIGHT));
            default -> o.max;
        };
    }
    public void set(Option o,int n){
        int bounded=Math.max(o.min,Math.min(o.max,n));
        int snapped=o.min+(int)Math.round((bounded-(double)o.min)/o.step)*o.step;
        values.put(o,Math.max(o.min,Math.min(upper(o),snapped)));
        if(o==Option.UV_SOURCE_Y&&get(Option.UV_SOURCE_HEIGHT)>upper(Option.UV_SOURCE_HEIGHT))values.put(Option.UV_SOURCE_HEIGHT,upper(Option.UV_SOURCE_HEIGHT));
        if(o==Option.OUTER_GAP&&get(Option.INNER_GAP)>get(o))values.put(Option.INNER_GAP,get(o));
    }
    /** Load integer scalars from an existing file. Missing adaptive toggle means legacy geometry. */
    public static SoftBodyConfig fromSavedValues(Map<String,Integer> parsed){
        SoftBodyConfig result=new SoftBodyConfig();
        result.set(Option.WIDTH,Option.WIDTH.min);result.set(Option.HEIGHT,Option.HEIGHT.min);
        for(var option:Option.values())if(option!=Option.WIDTH&&option!=Option.HEIGHT)
            result.set(option,parsed.getOrDefault(option.key(),option==Option.ADAPTIVE_CHEST?0:option.initial));
        for(var option:List.of(Option.WIDTH,Option.HEIGHT))
            result.set(option,parsed.getOrDefault(option.key(),option.initial));
        // Migrate pre-Segmented adaptive profiles once; subsequent explicit choices are retained.
        if(result.on(Option.ADAPTIVE_CHEST)&&!parsed.containsKey(Option.UV_SOURCE_Y.key())&&!parsed.containsKey(Option.UV_SOURCE_HEIGHT.key()))
            result.set(Option.TEXTURE_MODE,4);
        // Preserve existing explicit V3 values; approximate the old percentage only once.
        if(!parsed.containsKey(Option.SIZE_PX.key())&&parsed.containsKey(Option.CHEST_SIZE.key())){
            result.set(Option.SIZE_PX,(int)Math.round(400*Math.sqrt(result.get(Option.CHEST_SIZE)/100.0)));
        }
        return result;
    }
    public boolean visible(Option o){
        if(o==Option.CHEST_SIZE||o==Option.INNER_THRESHOLD)return false;
        boolean adaptive=on(Option.ADAPTIVE_CHEST);
        return switch(o){
            case UV_SOURCE_Y,UV_SOURCE_HEIGHT -> adaptive&&get(Option.TEXTURE_MODE)==4;
            case ASPECT_RATIO -> adaptive&&!on(Option.AUTO_ASPECT);
            case WEDGE_ROOT_WIDTH,WEDGE_ARM_CLEARANCE -> adaptive&&on(Option.WEDGE_CHEST);
            case THRESHOLD_PX,INNER_GROWTH,INNER_TILT,EDGE_OVERLAP,INNER_GAP -> adaptive&&!on(Option.WEDGE_CHEST);
            case SIZE_PX,WEDGE_CHEST,AUTO_ASPECT,DEPTH_RATIO,OUTER_TILT,
                OUTER_GAP,TEXTURE_MODE,FIRMNESS,HEAVY_DAMPING,WEIGHT_RESPONSE,BOUNCE_INTENSITY -> adaptive;
            case WIDTH,HEIGHT,DEPTH,GAP,CHEST_STRETCH,CHEST_POSE,CHEST_DAMPING,CHEST_MOTION,WALK,ANIMATION,ANIM_MAX -> !adaptive;
            default -> true;
        };
    }
    public void reset(Tab tab){
        // Reset coupled proportions atomically.
        for(var o:Option.values())if(o.tab==tab)values.put(o,o.initial);
    }
    public ChestJiggle.Tuning jiggleTuning(){
        return new ChestJiggle.Tuning(get(Option.JIGGLE_AMOUNT)/100.0,get(Option.JIGGLE_FREQUENCY)/10.0,
            get(Option.JIGGLE_DAMPING)/100.0,get(Option.JIGGLE_LIMIT)/100.0,
            get(Option.JIGGLE_LATERAL)/100.0,get(Option.JIGGLE_VERTICAL)/100.0,get(Option.JIGGLE_DEPTH)/100.0);
    }
    public SoftBodyMaterial material(){
        return new SoftBodyMaterial(get(Option.DENSITY),get(Option.STRETCH)*1e-6,
            get(Option.VOLUME)*1e-9,get(Option.POSE)*1e-6,
            SoftBodyMaterial.SILICONE.jointCompliance(),get(Option.DAMPING)/10.0);
    }
    public SoftBodyMaterial chestMaterial(){
        var m=material();
        return new SoftBodyMaterial(m.density(),m.stretchCompliance()*get(Option.CHEST_STRETCH),
            m.volumeCompliance(),m.poseCompliance()*get(Option.CHEST_POSE),m.jointCompliance(),
            m.damping()*get(Option.CHEST_DAMPING)/100.0);
    }
    public SoftBodySettings settings(){
        return new SoftBodySettings(get(Option.NODE)/16.0,get(Option.MESH)/16.0,get(Option.MAX_NODES),
            1.0/get(Option.HZ),get(Option.ITERATIONS),get(Option.SUBSTEPS),get(Option.RESET));
    }
    public BreastModelBox.Profile profile(){
        return new BreastModelBox.Profile(get(Option.WIDTH)/100.0,get(Option.HEIGHT)/100.0,
            get(Option.DEPTH)/100.0,get(Option.TOP)/100.0,get(Option.GAP)/100.0);
    }
    public AdaptiveChestProfile adaptiveProfile(){
        return new AdaptiveChestProfile(get(Option.CHEST_SIZE),get(Option.INNER_THRESHOLD),
            get(Option.INNER_TILT)/10.0,get(Option.OUTER_TILT)/10.0,get(Option.EDGE_OVERLAP)/100.0,
            get(Option.INNER_GAP)/100.0,get(Option.OUTER_GAP)/100.0);
    }
    public AdaptiveChestProfile pixelProfile(){
        return AdaptiveChestProfile.pixels(get(Option.SIZE_PX)/100.0,get(Option.THRESHOLD_PX)/100.0,
            get(Option.INNER_TILT)/10.0,get(Option.OUTER_TILT)/10.0,get(Option.EDGE_OVERLAP)/100.0,
            get(Option.INNER_GAP)/100.0,get(Option.OUTER_GAP)/100.0,get(Option.ASPECT_RATIO)/100.0,
            get(Option.DEPTH_RATIO)/100.0,get(Option.INNER_GROWTH)/100.0).withAutoAspect(on(Option.AUTO_ASPECT))
            .withWedge(on(Option.WEDGE_CHEST)?new AdaptiveChestProfile.WedgeOptions(get(Option.WEDGE_ROOT_WIDTH)/100.0,get(Option.WEDGE_ARM_CLEARANCE)/100.0):null);
    }
    public SoftBodyMaterial heavyChestMaterial(){
        return HeavyChestMotion.material(material(),get(Option.SIZE_PX)/100.0,
            get(Option.FIRMNESS)/100.0,get(Option.HEAVY_DAMPING)/100.0);
    }
    public ChestUVMapper.Mode textureMode(){
        return switch(get(Option.TEXTURE_MODE)){
            case 0->ChestUVMapper.Mode.FIXED;
            case 1->ChestUVMapper.Mode.ADAPTIVE;
            case 2->ChestUVMapper.Mode.EXPANSION;
            case 3->ChestUVMapper.Mode.ANCHORED;
            case 4->ChestUVMapper.Mode.SEGMENTED;
            default->throw new IllegalArgumentException("texture mode");
        };
    }
    public BreastModelBox.Front front(){return on(Option.FRONT)?BreastModelBox.Front.POSITIVE_Z:BreastModelBox.Front.NEGATIVE_Z;}
    public boolean sameTemplate(SoftBodyConfig other){
        for(var o:Option.values())if((o.tab==Tab.MATERIAL||o.tab==Tab.GEOMETRY||o.tab==Tab.BODY||
            o.tab==Tab.PERFORMANCE||o==Option.CHEST||o==Option.ENABLED||o==Option.PLAYER)&&get(o)!=other.get(o))return false;
        return true;
    }
    @Override public boolean equals(Object other){return other instanceof SoftBodyConfig c&&values.equals(c.values);}
    @Override public int hashCode(){return values.hashCode();}
}
