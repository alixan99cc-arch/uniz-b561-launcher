package cars020.tools;
import android.app.*;
import android.content.*;
import android.hardware.usb.*;
import android.os.*;
import android.graphics.Color;
import android.widget.*;
import java.io.*;
import java.math.BigInteger;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.*;
import java.security.spec.*;
import java.util.*;
import javax.crypto.Cipher;

public final class MainActivity extends Activity {
    static final String PERMISSION = "cars020.tools.USB_PERMISSION";
    UsbManager usb;
    TextView log;
    ScrollView scroll;
    Button adb, fastboot, install, reboot;
    boolean busy;
    final BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            if (PERMISSION.equals(i.getAction()) && !i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false))
                say("USB icazəsi verilmədi.");
            else if (PERMISSION.equals(i.getAction())) say("USB icazəsi verildi. Əməliyyatı təkrar seç.");
        }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        usb = (UsbManager)getSystemService(USB_SERVICE);
        IntentFilter filter = new IntentFilter(PERMISSION);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24,24,24,24);
        box.setBackgroundColor(0xff101927);
        TextView title = new TextView(this);
        title.setText("CARS020  /  UNI-Z Tools");
        title.setTextSize(24);
        title.setTextColor(0xff57e3cf);
        box.addView(title);
        adb = new Button(this); adb.setText("ADB · Model və Android versiyası");
        fastboot = new Button(this); fastboot.setText("Fastboot · Məhsul və protokol");
        box.addView(adb); box.addView(fastboot);
        install = new Button(this); install.setText("ADB · APK quraşdır");
        reboot = new Button(this); reboot.setText("ADB · Yenidən başlat");
        box.addView(install); box.addView(reboot);
        install.setOnClickListener(v -> {
            Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/vnd.android.package-archive")
                .addCategory(Intent.CATEGORY_OPENABLE);
            try { startActivityForResult(picker, 20); }
            catch (ActivityNotFoundException e) { say("Fayl seçici tapılmadı."); }
        });
        reboot.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Yenidən başlat")
            .setMessage("Qoşulu multimedia cihazı yenidən başladılacaq.")
            .setNegativeButton("Geri",null).setPositiveButton("Başlat",(dialog,which)->run(false,null,true)).show());
        scroll = new ScrollView(this);
        log = new TextView(this); log.setTextColor(Color.WHITE); log.setTextIsSelectable(true);
        scroll.addView(log); box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(box);
        adb.setOnClickListener(v -> run(false)); fastboot.setOnClickListener(v -> run(true));
        say("Maşının multimedia blokunu USB OTG ilə qoş və rejimi seç.");
    }
    @Override protected void onDestroy() { unregisterReceiver(receiver); super.onDestroy(); }
    void say(String s) {
        runOnUiThread(() -> { if (!isDestroyed()) { log.append(s+"\n"); scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN)); } });
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        if(request!=20 || result!=RESULT_OK || data==null || data.getData()==null) return;
        final android.net.Uri apk=data.getData();
        new AlertDialog.Builder(this).setTitle("APK quraşdır")
            .setMessage("Seçilmiş APK qoşulu multimedia cihazına quraşdırılacaq.")
            .setNegativeButton("Geri",null).setPositiveButton("Quraşdır",(dialog,which)->run(false,apk,false)).show();
    }
    void run(boolean fb) { run(fb,null,false); }
    void run(boolean fb, android.net.Uri apk, boolean restart) {
        if (busy) return;
        UsbDevice selected = null; UsbInterface iface = null;
        for (UsbDevice d : usb.getDeviceList().values()) {
            for (int j=0;j<d.getInterfaceCount();j++) {
                UsbInterface f=d.getInterface(j);
                if (f.getInterfaceClass()!=255 || f.getInterfaceSubclass()!=66 || f.getInterfaceProtocol()!=(fb?3:1)) continue;
                if (selected!=null) { say("Birdən çox uyğun USB interfeysi var. Yalnız hədəf cihazı qoş."); return; }
                selected=d; iface=f;
            }
        }
        if (selected==null) { say("Bu rejimdə uyğun USB interfeysi tapılmadı."); return; }
        if (!usb.hasPermission(selected)) {
            Intent i = new Intent(PERMISSION).setPackage(getPackageName());
            usb.requestPermission(selected, PendingIntent.getBroadcast(this, 0, i, PendingIntent.FLAG_UPDATE_CURRENT |
                (Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0)));
            return;
        }
        final UsbDevice d=selected; final UsbInterface f=iface;
        busy=true; adb.setEnabled(false); fastboot.setEnabled(false); install.setEnabled(false); reboot.setEnabled(false);
        new Thread(() -> {
            try (Link link = new Link(usb,d,f)) {
                if (fb) {
                    say("Məhsul: "+variable(link,"product"));
                    say("Protokol: "+variable(link,"version"));
                } else {
                    Session session = new Session(link);
                    session.connect(key());
                    if(apk!=null) installApk(session,apk);
                    else if(restart) {
                        session.open("reboot:",1);
                        say("Yenidən başlatma sorğusu qəbul edildi.");
                    } else {
                        say("Model: "+session.property("ro.product.model",1));
                        say("Android: "+session.property("ro.build.version.release",2));
                        say("Build: "+session.property("ro.build.display.id",3));
                    }
                }
            } catch (Exception e) { say("Xəta: "+e.getMessage()); }
            finally { runOnUiThread(() -> { busy=false; adb.setEnabled(true); fastboot.setEnabled(true); install.setEnabled(true); reboot.setEnabled(true); }); }
        }, "cars020-usb").start();
    }
    void installApk(Session session, android.net.Uri uri) throws Exception {
        File cache=File.createTempFile("cars020-", ".apk", getCacheDir());
        try {
            try(InputStream in=getContentResolver().openInputStream(uri); OutputStream out=new FileOutputStream(cache)){
                if(in==null) throw new IOException("APK faylı oxunmadı.");
                byte[] buffer=new byte[32768]; long length=0;
                for(int n;(n=in.read(buffer))!=-1;){
                    length+=n;
                    if(length>256L*1024*1024) throw new IOException("APK 256 MB limitini keçir.");
                    out.write(buffer,0,n);
                }
            }
            try(java.util.zip.ZipFile zip=new java.util.zip.ZipFile(cache)){
                if(zip.getEntry("AndroidManifest.xml")==null) throw new IOException("APK manifesti tapılmadı.");
            }
            String destination="/data/local/tmp/cars020-"+UUID.randomUUID()+".apk";
            say("APK USB ilə ötürülür.");
            session.push(cache,destination,1);
            try {
                say("Android paket meneceri ilə quraşdırılır.");
                String result=session.shell("pm install -r "+destination,2,120000);
                if(!java.util.Arrays.asList(result.split("\\r?\\n")).contains("Success"))
                    throw new IOException("Quraşdırma uğursuz oldu: "+result);
                say("APK quraşdırıldı.");
            } finally {
                try { session.shell("rm -f "+destination,3,8000); }
                catch(IOException e) { say("Müvəqqəti APK faylı silinmədi."); }
            }
        } finally { cache.delete(); }
    }
    KeyPair key() throws Exception {
        android.content.SharedPreferences preferences = getSharedPreferences("adb_identity",MODE_PRIVATE);
        String priv = preferences.getString("private",null), pub=preferences.getString("public",null);
        KeyFactory factory=KeyFactory.getInstance("RSA");
        if(priv!=null && pub!=null) return new KeyPair(factory.generatePublic(new X509EncodedKeySpec(decode(pub))),
            factory.generatePrivate(new PKCS8EncodedKeySpec(decode(priv))));
        KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair key=generator.generateKeyPair();
        if(!preferences.edit().putString("private",encode(key.getPrivate().getEncoded())).putString("public",encode(key.getPublic().getEncoded())).commit())
            throw new IOException("ADB açarı saxlanmadı.");
        return key;
    }
    static byte[] decode(String s){ return android.util.Base64.decode(s,android.util.Base64.NO_WRAP); }
    static String encode(byte[] b){ return android.util.Base64.encodeToString(b,android.util.Base64.NO_WRAP); }
    static byte[] bytes(String s){ return s.getBytes(StandardCharsets.UTF_8); }
    static String string(byte[] b){ return new String(b,StandardCharsets.UTF_8); }
    static ByteBuffer le(int n){ return ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN); }

    static final class Link implements AutoCloseable {
        final UsbDeviceConnection connection;
        final UsbInterface iface;
        final UsbEndpoint in, out;
        Link(UsbManager manager,UsbDevice device,UsbInterface iface) throws IOException {
            this.iface=iface;
            UsbEndpoint read=null,write=null;
            for(int i=0;i<iface.getEndpointCount();i++){
                UsbEndpoint ep=iface.getEndpoint(i);
                if(ep.getType()!=UsbConstants.USB_ENDPOINT_XFER_BULK) continue;
                if(ep.getDirection()==UsbConstants.USB_DIR_IN) read=ep; else write=ep;
            }
            if(read==null || write==null) throw new IOException("USB bulk kanalları yoxdur.");
            in=read; out=write; connection=manager.openDevice(device);
            if(connection==null) throw new IOException("USB cihazı açılmadı.");
            if(!connection.claimInterface(iface,true)){ connection.close(); throw new IOException("USB interfeysi açılmadı."); }
        }
        void write(byte[] b) throws IOException {
            for(int offset=0;offset<b.length;){
                int n=connection.bulkTransfer(out,b,offset,Math.min(16384,b.length-offset),5000);
                if(n<=0) throw new IOException("USB yazma dayandı.");
                offset+=n;
            }
        }
        byte[] exact(int size,int timeout) throws IOException {
            byte[] b=new byte[size];
            long deadline=SystemClock.elapsedRealtime()+timeout;
            for(int offset=0;offset<size;){
                int remaining=(int)(deadline-SystemClock.elapsedRealtime());
                if(remaining<=0) throw new IOException("USB cavab vaxtı bitdi.");
                int n=connection.bulkTransfer(in,b,offset,Math.min(16384,size-offset),remaining);
                if(n<=0) throw new IOException("USB cavabı gəlmədi və ya əlaqə kəsildi.");
                offset+=n;
            }
            return b;
        }
        String fastbootPacket(int timeout) throws IOException {
            byte[] data=new byte[64];
            int n=connection.bulkTransfer(in,data,data.length,timeout);
            if(n<4) throw new IOException("Fastboot cavabı gəlmədi.");
            return string(Arrays.copyOf(data,n));
        }
        public void close(){ connection.releaseInterface(iface); connection.close(); }
    }
    String variable(Link link,String name) throws IOException {
        link.write(bytes("getvar:"+name));
        for(int i=0;i<100;i++){
            String response=link.fastbootPacket(5000);
            String body=response.substring(4).trim();
            switch(response.substring(0,4)){
                case "OKAY": return body;
                case "INFO": case "TEXT": say(body); break;
                case "FAIL": throw new IOException("Fastboot: "+body);
                default: throw new IOException("Gözlənilməyən Fastboot cavabı.");
            }
        }
        throw new IOException("Fastboot cavab limiti.");
    }
    static final class Packet {
        final int command,a,b;
        final byte[] data;
        Packet(int command,int a,int b,byte[] data){this.command=command;this.a=a;this.b=b;this.data=data;}
    }
    final class Session {
        final Link link;
        int maxPayload=4096;
        Session(Link link){this.link=link;}
        int command(String s){ return ByteBuffer.wrap(bytes(s)).order(ByteOrder.LITTLE_ENDIAN).getInt(); }
        int checksum(byte[] data){ int sum=0; for(byte b:data) sum+=b&255; return sum; }
        void send(String type,int a,int b,byte[] data) throws IOException {
            int c=command(type);
            link.write(le(24).putInt(c).putInt(a).putInt(b).putInt(data.length).putInt(checksum(data)).putInt(~c).array());
            link.write(data);
        }
        Packet read(int timeout) throws IOException {
            ByteBuffer h=ByteBuffer.wrap(link.exact(24,timeout)).order(ByteOrder.LITTLE_ENDIAN);
            int c=h.getInt(),a=h.getInt(),b=h.getInt(),size=h.getInt(),sum=h.getInt();
            if(h.getInt()!=~c || size<0 || size>4096) throw new IOException("ADB paket başlığı yanlışdır.");
            byte[] data=link.exact(size,timeout);
            if(sum!=0 && sum!=checksum(data)) throw new IOException("ADB paket yoxlaması uğursuz oldu.");
            return new Packet(c,a,b,data);
        }
        void connect(KeyPair key) throws Exception {
            send("CNXN",0x01000000,4096,bytes("host::\0"));
            Packet p=read(5000);
            if(p.command==command("AUTH") && p.a==1){
                if(p.data.length!=20) throw new IOException("ADB AUTH token ölçüsü yanlışdır.");
                byte[] prefix={0x30,0x21,0x30,0x09,0x06,0x05,0x2b,0x0e,0x03,0x02,0x1a,0x05,0x00,0x04,0x14};
                Cipher cipher=Cipher.getInstance("RSA/ECB/PKCS1Padding");
                cipher.init(Cipher.ENCRYPT_MODE,key.getPrivate());
                send("AUTH",2,0,cipher.doFinal(ByteBuffer.allocate(35).put(prefix).put(p.data).array()));
                p=read(5000);
                if(p.command==command("AUTH") && p.a==1){
                    say("Maşının ekranında USB debugging icazəsini təsdiqlə.");
                    send("AUTH",3,0,publicKey((RSAPublicKey)key.getPublic()));
                    p=read(60000);
                }
            }
            if(p.command!=command("CNXN") || p.b<=0) throw new IOException("ADB əlaqəsi təsdiqlənmədi.");
            maxPayload=Math.min(4096,p.b);
        }
        int open(String service,int id) throws IOException {
            send("OPEN",id,0,bytes(service+"\0"));
            Packet p=read(5000);
            if(p.command!=command("OKAY") || p.b!=id || p.a==0) throw new IOException("ADB xidməti açılmadı.");
            return p.a;
        }
        void writeStream(int id,int remote,byte[] payload) throws IOException {
            for(int offset=0;offset<payload.length;){
                int end=Math.min(offset+maxPayload,payload.length);
                send("WRTE",id,remote,Arrays.copyOfRange(payload,offset,end));
                Packet p=read(8000);
                if(p.command!=command("OKAY") || p.a!=remote || p.b!=id) throw new IOException("ADB ötürmə təsdiqi gəlmədi.");
                offset=end;
            }
        }
        byte[] record(String type,int value,byte[] data) {
            return le(8+data.length).putInt(command(type)).putInt(value).put(data).array();
        }
        void push(File apk,String destination,int id) throws IOException {
            int remote=open("sync:",id);
            try {
                byte[] name=bytes(destination+",0644");
                writeStream(id,remote,record("SEND",name.length,name));
                try(InputStream file=new FileInputStream(apk)){
                    byte[] buffer=new byte[16384];
                    for(int n;(n=file.read(buffer))!=-1;)
                        writeStream(id,remote,record("DATA",n,Arrays.copyOf(buffer,n)));
                }
                writeStream(id,remote,record("DONE",(int)(System.currentTimeMillis()/1000),new byte[0]));
                ByteArrayOutputStream result=new ByteArrayOutputStream();
                for(int i=0;i<16 && result.size()<8;i++){
                    Packet p=read(8000);
                    if(p.command!=command("WRTE") || p.a!=remote || p.b!=id) throw new IOException("ADB sync cavabı yanlışdır.");
                    result.write(p.data);
                    send("OKAY",id,remote,new byte[0]);
                }
                byte[] status=result.toByteArray();
                if(status.length<8 || ByteBuffer.wrap(status).order(ByteOrder.LITTLE_ENDIAN).getInt()!=command("OKAY"))
                    throw new IOException("ADB faylı qəbul etmədi.");
            } finally {
                send("CLSE",id,remote,new byte[0]);
                Packet closed=read(8000);
                if(closed.command!=command("CLSE") || closed.b!=id) throw new IOException("ADB sync bağlanmadı.");
            }
        }
        String property(String name,int id) throws IOException {
            String value=shell("getprop "+name,id,5000);
            if(value.isEmpty()) throw new IOException("ADB boş cavab qaytardı: "+name);
            return value;
        }
        String shell(String arguments,int id,int timeout) throws IOException {
            int remote=open("shell:"+arguments,id);
            Packet p;
            ByteArrayOutputStream result=new ByteArrayOutputStream();
            for(int i=0;i<64;i++){
                p=read(timeout);
                if(p.a!=remote || p.b!=id) throw new IOException("ADB stream identifikatoru yanlışdır.");
                if(p.command==command("CLSE")){
                    send("CLSE",id,remote,new byte[0]);
                    return string(result.toByteArray()).trim();
                }
                if(p.command!=command("WRTE")) throw new IOException("Gözlənilməyən ADB cavabı.");
                result.write(p.data);
                send("OKAY",id,remote,new byte[0]);
            }
            throw new IOException("ADB cavab limiti.");
        }
    }
    static byte[] publicKey(RSAPublicKey key){
        BigInteger n=key.getModulus(), radix=BigInteger.ONE.shiftLeft(32);
        ByteBuffer b=le(524);
        b.putInt(64).putInt(n.modInverse(radix).negate().intValue());
        words(b,n); words(b,BigInteger.ONE.shiftLeft(4096).mod(n));
        b.putInt(key.getPublicExponent().intValue());
        return bytes(encode(b.array())+" cars020@android\0");
    }
    static void words(ByteBuffer b,BigInteger n){
        for(int i=0;i<64;i++) b.putInt(n.shiftRight(i*32).intValue());
    }
}
