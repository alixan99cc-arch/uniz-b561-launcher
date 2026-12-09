package az.cars020.usb;
import android.app.Activity;
import android.os.Bundle;
import android.hardware.usb.*;
import android.content.Context;
import android.widget.*;
public class MainActivity extends Activity {
 TextView log;
 @Override public void onCreate(Bundle b){super.onCreate(b);
 LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,24,24,24);
 TextView t=new TextView(this);t.setText("CARS020 • USB / Fastboot TEST");t.setTextSize(24);l.addView(t);
 Button scan=new Button(this);scan.setText("USB cihazlarını yoxla");l.addView(scan);
 log=new TextView(this);l.addView(log);setContentView(l);scan.setOnClickListener(v->scan());scan();}
 void scan(){UsbManager m=(UsbManager)getSystemService(Context.USB_SERVICE);StringBuilder s=new StringBuilder();
 for(UsbDevice d:m.getDeviceList().values()){s.append(String.format("USB %04x:%04x\n",d.getVendorId(),d.getProductId()));
 for(int i=0;i<d.getInterfaceCount();i++){UsbInterface f=d.getInterface(i);boolean adb=f.getInterfaceClass()==255&&f.getInterfaceSubclass()==66&&f.getInterfaceProtocol()==1;boolean fast=f.getInterfaceClass()==255&&f.getInterfaceSubclass()==66&&f.getInterfaceProtocol()==3;s.append(adb?"ADB interface\n":fast?"Fastboot interface\n":"Other interface\n");}}
 log.setText(s.length()==0?"USB cihazı tapılmadı":s.toString());}
}
