package kz.cartuning.player;

/**
 * CAR TUNING KZ DSP core v1.
 * Allocation-free biquad sample processor used by the Media3 PCM output chain.
 */
public final class CarDspProcessor {
    public static final int BANDS = 10;
    public static final float[] CENTER_HZ = {31.25f,62.5f,125f,250f,500f,1000f,2000f,4000f,8000f,16000f};
    private final Biquad[] left = new Biquad[BANDS];
    private final Biquad[] right = new Biquad[BANDS];
    private final float[] gains = new float[BANDS];
    private float preamp = 1f;
    private int sampleRate = 48000;
    private float limiterCeiling = 0.98f;

    public CarDspProcessor() {
        for(int i=0;i<BANDS;i++){ left[i]=new Biquad(); right[i]=new Biquad(); }
    }
    public synchronized void setBandGainDb(int band,float db,int sampleRate) {
        if(band<0||band>=BANDS) throw new IllegalArgumentException("band");
        if (sampleRate > 0) this.sampleRate = sampleRate;
        gains[band]=Math.max(-12f,Math.min(12f,db));
        left[band].configurePeak(this.sampleRate,CENTER_HZ[band],1.0f,gains[band]);
        right[band].configurePeak(this.sampleRate,CENTER_HZ[band],1.0f,gains[band]);
    }
    public synchronized void configureSampleRate(int rate) {
        if (rate <= 0) return;
        sampleRate = rate;
        for (int i = 0; i < BANDS; i++) {
            left[i].configurePeak(sampleRate, CENTER_HZ[i], 1.0f, gains[i]);
            right[i].configurePeak(sampleRate, CENTER_HZ[i], 1.0f, gains[i]);
        }
    }
    public synchronized void setPreampDb(float db){ preamp=(float)Math.pow(10.0,Math.max(-12,Math.min(6,db))/20.0); }
    public float getPreampDb(){ return (float)(20.0*Math.log10(preamp)); }
    public synchronized float getBandGainDb(int band){ if(band<0||band>=BANDS) throw new IllegalArgumentException("band"); return gains[band]; }
    public void setLimiterCeiling(float ceiling){ limiterCeiling=Math.max(0.5f,Math.min(0.999f,ceiling)); }
    public float processSample(float input,int channel) {
        float x=input*preamp;
        Biquad[] chain=(channel&1)==0?left:right;
        for(Biquad filter:chain) x=filter.process(x);
        // Smooth soft-knee safety stage; prevents hard digital clipping.
        float a=Math.abs(x);
        if(a>limiterCeiling) x=Math.copySign(limiterCeiling+(1f-limiterCeiling)*(float)Math.tanh((a-limiterCeiling)/(1f-limiterCeiling)),x);
        return Math.max(-1f,Math.min(1f,x));
    }
    public void reset(){ for(Biquad b:left)b.reset(); for(Biquad b:right)b.reset(); }

    private static final class Biquad {
        private float b0=1,b1=0,b2=0,a1=0,a2=0,z1=0,z2=0;
        private volatile float targetB0=1,targetB1=0,targetB2=0,targetA1=0,targetA2=0;
        private volatile int rampRemaining=0;
        void configurePeak(int rate,float hz,float q,float db) {
            if(rate<=0)return;
            double w=2.0*Math.PI*Math.min(hz,rate*0.45)/rate;
            double cw=Math.cos(w), sw=Math.sin(w), A=Math.pow(10.0,db/40.0);
            double alpha=sw/(2.0*Math.max(0.1,q));
            double aa0=1.0+alpha/A;
            targetB0=(float)((1.0+alpha*A)/aa0); targetB1=(float)((-2.0*cw)/aa0); targetB2=(float)((1.0-alpha*A)/aa0);
            targetA1=(float)((-2.0*cw)/aa0); targetA2=(float)((1.0-alpha/A)/aa0);
            rampRemaining=256;
        }
        float process(float x) {
            int remaining = rampRemaining;
            if (remaining > 0) {
                b0 += (targetB0 - b0) / remaining;
                b1 += (targetB1 - b1) / remaining;
                b2 += (targetB2 - b2) / remaining;
                a1 += (targetA1 - a1) / remaining;
                a2 += (targetA2 - a2) / remaining;
                rampRemaining = remaining - 1;
            }
            float y=b0*x+z1;
            z1=b1*x-a1*y+z2; z2=b2*x-a2*y;
            return y;
        }
        void reset(){z1=0;z2=0;}
    }
}
