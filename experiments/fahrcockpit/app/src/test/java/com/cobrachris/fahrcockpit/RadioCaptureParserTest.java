package com.cobrachris.fahrcockpit;
import java.io.*;
import java.util.zip.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class RadioCaptureParserTest {
    private static byte[] capture(boolean withChannel) throws IOException {
        ByteArrayOutputStream b=new ByteArrayOutputStream();
        DataOutputStream d=new DataOutputStream(b);
        d.writeBytes("btsnoop");d.writeByte(0);d.writeInt(1);d.writeInt(1002);
        if(withChannel) {
            packet(d,false,0,new byte[]{2,1,0,12,0,8,0,1,0,2,1,4,0,0x17,0,0x40,0});
            packet(d,true,1,new byte[]{2,1,0,16,0,12,0,1,0,3,1,8,0,0x41,0,0x40,0,0,0,0,0});
        }
        packet(d,true,100,new byte[]{2,1,0,12,0,8,0,0x40,0,0,0x11,0x0e,0,0x48,0x7c,0x49,0});
        packet(d,true,5100,new byte[]{2,1,0,12,0,8,0,0x40,0,0x10,0x11,0x0e,0,0x48,0x7c,(byte)0xc9,0});
        packet(d,false,6000,new byte[]{2,1,0,12,0,8,0,0x40,0,0,0x11,0x0e,0,0x48,0x7c,0x4b,0});
        return b.toByteArray();
    }
    private static void packet(DataOutputStream d,boolean rx,long ms,byte[] p)throws IOException{
        d.writeInt(p.length);d.writeInt(p.length);d.writeInt(rx?1:0);d.writeInt(0);d.writeLong(ms*1000);d.write(p);
    }
    @Test public void decodesReceivedCommandsAndIgnoresOutgoing()throws Exception{
        RadioCaptureParser.Result r=RadioCaptureParser.parse(new ByteArrayInputStream(capture(true)));
        assertEquals(2,r.verified);assertEquals(0,r.candidates);
        assertTrue(r.report().contains("FAST_FORWARD | DOWN"));assertTrue(r.report().contains("FAST_FORWARD | UP"));
        assertFalse(r.report().contains("NEXT |"));
    }
    @Test public void distinguishesMissingHandshake()throws Exception{
        RadioCaptureParser.Result r=RadioCaptureParser.parse(new ByteArrayInputStream(capture(false)));
        assertEquals(0,r.verified);assertEquals(2,r.candidates);
    }
    @Test public void zipOnlyReadsNamedLogAndDoesNotExposeOtherData()throws Exception{
        ByteArrayOutputStream b=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(b)){
            z.putNextEntry(new ZipEntry("bugreport.txt"));z.write("PRIVATE_RAW_TEXT".getBytes());z.closeEntry();
            z.putNextEntry(new ZipEntry("FS/data/misc/bluetooth/logs/btsnoop_hci.log"));z.write(capture(true));z.closeEntry();
        }
        RadioCaptureParser.Result r=RadioCaptureParser.parse(new ByteArrayInputStream(b.toByteArray()));
        assertEquals(1,r.files);assertEquals(2,r.verified);assertFalse(r.report().contains("PRIVATE_RAW_TEXT"));
    }
    @Test public void disconnectInvalidatesConfirmedChannel()throws Exception{
        ByteArrayOutputStream b=new ByteArrayOutputStream();
        b.write(capture(true));
        DataOutputStream d=new DataOutputStream(b);
        packet(d,true,6100,new byte[]{4,5,4,0,1,0,0x13});
        packet(d,true,6200,new byte[]{2,1,0,12,0,8,0,0x40,0,0,0x11,0x0e,0,0x48,0x7c,0x4b,0});
        RadioCaptureParser.Result r=RadioCaptureParser.parse(new ByteArrayInputStream(b.toByteArray()));
        assertEquals(2,r.verified);assertEquals(1,r.candidates);
    }
    @Test(expected=IOException.class) public void rejectsTruncatedRecord()throws Exception{
        byte[] b=capture(true);RadioCaptureParser.parse(new ByteArrayInputStream(java.util.Arrays.copyOf(b,b.length-1)));
    }
}
