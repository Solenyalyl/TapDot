package cn.tapdot.clicker;

import java.util.ArrayList;
import java.util.List;

public class LoopTest implements TapLoop.Port {
    long clock;
    final List<Runnable> jobs=new ArrayList<>();
    final List<Long> times=new ArrayList<>();
    Runnable ok,cancel;
    boolean accepted=true;
    int completed;
    String reason;
    TapLoop loop=new TapLoop(this);
    public long now(){return clock;}
    public void at(Runnable r,long t){jobs.add(r);times.add(t);}
    public void remove(Runnable r){int i=jobs.indexOf(r);if(i>=0){jobs.remove(i);times.remove(i);}}
    public boolean send(Runnable a,Runnable b){ok=a;cancel=b;return accepted;}
    public void changed(int done,boolean active,String msg){completed=done;reason=msg;}
    void runNext(){
        check(jobs.size()==1);
        clock=times.remove(0);
        jobs.remove(0).run();
    }
    void finish(long latency){clock+=latency;ok.run();}
    static void check(boolean test){if(!test)throw new AssertionError();}
    static void invalid(String a,String b){
        try {Plan.parse(a,b);throw new AssertionError();}
        catch(IllegalArgumentException expected){}
    }
    void run(){
        invalid("0","100");invalid("2","");invalid("3","0");invalid("3","3600001");
        invalid("1000000","100");invalid("x","4");invalid("1","1.2");
        check(Plan.parse("999999","3600000").total==999999);
        Plan plan=Plan.parse("10","500");
        loop.start(plan);loop.start(new Plan(1,1));
        for(int i=0;i<10;i++){
            runNext();check(clock==200+i*500); finish(18);check(completed==i+1);
        }
        check(!loop.running() && jobs.isEmpty());
        loop.start(new Plan(2,1));runNext();long started=clock;
        finish(34);runNext();check(clock==started+34);finish(20);
        check(!loop.running() && completed==2);
        loop.start(plan);loop.stop("manual");check(jobs.isEmpty());
        loop.start(plan);runNext();Runnable stale=ok,oldCancel=cancel;
        loop.stop("manual");loop.start(new Plan(1,600));runNext();
        stale.run();oldCancel.run();check(loop.running() && completed==0);
        finish(13);check(completed==1 && !loop.running());
        loop.start(plan);runNext();cancel.run();check(!loop.running() && jobs.isEmpty());
        loop.start(plan);runNext();runNext();check(!loop.running() && reason.contains("超时"));
        accepted=false;loop.start(plan);runNext();check(!loop.running() && jobs.isEmpty());
        accepted=true;loop.start(new Plan(5000,5));
        for(int i=0;i<5000;i++){runNext();finish(i%20);}
        check(!loop.running() && completed==5000 && jobs.isEmpty());
        System.out.println("PASS: validation, timing, slow callbacks, stop/restart, cancellation, rejection, timeout and 5000 taps (simulated)");
    }
    public static void main(String[] args){new LoopTest().run();}
}
