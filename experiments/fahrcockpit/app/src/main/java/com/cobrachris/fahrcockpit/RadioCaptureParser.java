package com.cobrachris.fahrcockpit;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Read-only, bounded H4 BTSnoop parser. Emits only incoming AVRCP key operations.
 * No raw packets, addresses, track metadata, file names or wall-clock timestamps.
 * Supports complete ACL/L2CAP and single AVCTP frames; no fragmented/filtered
 * payload reconstruction. Channel-confirmed vs signature-only are distinct.
 */
final class RadioCaptureParser {
    static final long MAX_BYTES = 512L * 1024 * 1024;
    private static final int MAX_RECORD = 65540, MAX_EVENTS = 128, MAX_ENTRIES = 20000;
    private static final long MAX_NANOS = 90_000_000_000L;
    private static final byte[] MAGIC = {'b','t','s','n','o','o','p',0};
    static final class Result {
        int files, unsupported, dropped, candidates, verified;
        final ArrayDeque<String> events = new ArrayDeque<>();
        void add(String event) {
            if (events.size() == MAX_EVENTS) { events.removeFirst(); dropped++; }
            events.addLast(event);
        }
        String report() {
            StringBuilder s = new StringBuilder("FahrCockpit Bluetooth-Radiotastendiagnose\n")
                .append("H4-Logs: ").append(files).append(" | nicht unterstützt: ").append(unsupported)
                .append("\nKanal bestätigt: ").append(verified)
                .append(" | nur AVRCP-Signatur (unbestätigt): ").append(candidates)
                .append(" | ältere Ereignisse ausgelassen: ").append(dropped)
                .append("\nNur empfangene Vor-/Zurück-/Spulbefehle; Zeit relativ je Log.\n");
            for (String line : events) s.append(line).append('\n');
            if (events.isEmpty()) s.append("Keine passenden Befehle erfasst. Kein Beweis, dass das Radio nichts sendet.\n");
            return s.append("Andere Bluetooth-Fernbedienungen nicht ausgeschlossen. Fragmentierte oder gefilterte Pakete werden nicht ausgewertet.\n").toString();
        }
    }
    private static final class Limit extends FilterInputStream {
        long left = MAX_BYTES;
        final long start;
        Limit(InputStream in, long start) { super(in); this.start = start; }
        void check() throws IOException {
            if (Thread.currentThread().isInterrupted() || System.nanoTime()-start > MAX_NANOS)
                throw new IOException("limit");
        }
        @Override public int read() throws IOException {
            check(); if (left <= 0) throw new IOException("limit");
            int v=super.read(); if(v>=0) left--; return v;
        }
        @Override public int read(byte[] b,int off,int len) throws IOException {
            check(); if (len==0) return 0;
            if (left <= 0) throw new IOException("limit");
            int n=super.read(b,off,(int)Math.min(left,len)); if(n>0) left-=n; return n;
        }
    }
    static Result parse(InputStream input) throws IOException {
        long start=System.nanoTime();
        BufferedInputStream b=new BufferedInputStream(new Limit(input,start));
        b.mark(8); byte[] head=new byte[4]; new DataInputStream(b).readFully(head); b.reset();
        Result result=new Result();
        if (head[0]=='P' && head[1]=='K' && head[2]==3 && head[3]==4) {
            try(ZipInputStream zip=new ZipInputStream(b)) {
                Limit inflated=new Limit(zip,start);
                byte[] scratch=new byte[8192];
                ZipEntry entry;
                int entries=0;
                while((entry=zip.getNextEntry())!=null) {
                    if(++entries>MAX_ENTRIES) throw new IOException("limit");
                    String name=entry.getName().toLowerCase(Locale.ROOT);
                    String leaf=name.substring(name.lastIndexOf('/')+1);
                    if(!entry.isDirectory() && leaf.startsWith("btsnoop_hci")
                            && (leaf.endsWith(".log")||leaf.endsWith(".log.last"))) {
                        parseLog(inflated,result);
                    }
                    // Bound all decompressed entries, even unrelated ones; never extract to disk.
                    while(inflated.read(scratch)!=-1) {}
                    zip.closeEntry();
                }
            }
        } else parseLog(b,result);
        return result;
    }
    private static int u(byte v) { return v & 255; }
    private static int le(byte[] b,int i) {return u(b[i]) | (u(b[i+1])<<8);}
    private static boolean prefix(byte[] b) {return Arrays.equals(b,MAGIC);}
    private static void parseLog(InputStream source,Result out) throws IOException {
        DataInputStream in=new DataInputStream(source);
        byte[] magic=new byte[8];
        in.readFully(magic);
        if(!prefix(magic)) {out.unsupported++;return;}
        int version=in.readInt(), link=in.readInt();
        if(version!=1 || link!=1002) {out.unsupported++;return;} // HCI UART H4
        int number=++out.files;
        Map<Integer,Boolean> incomingControl=new HashMap<>();
        Map<Integer,Integer> pending=new HashMap<>();
        long first=-1;
        byte[] frame=new byte[MAX_RECORD];
        while(true) {
            int high=in.read(); if(high<0)break;
            int original=(high<<24)|(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();
            int included=in.readInt(), flags=in.readInt();
            in.readInt(); long ts=in.readLong();
            if(included<1 || included>MAX_RECORD || original<included)throw new IOException("record");
            in.readFully(frame,0,included);
            if(first<0)first=ts;
            boolean rx=(flags&1)!=0;
            // An HCI handle can be reused after disconnect. Never carry a
            // confirmed L2CAP channel into a subsequent connection.
            if(rx && included>=7 && frame[0]==4 && u(frame[1])==5
                    && u(frame[2])==4 && frame[3]==0) {
                int disconnected=le(frame,4)&0xfff;
                incomingControl.keySet().removeIf(k -> (k>>>16)==disconnected);
                pending.keySet().removeIf(k -> (k>>>9)==disconnected);
                continue;
            }
            // Only complete, non-broadcast ACL payloads. Continuations not interpreted.
            if(included<9 || frame[0]!=2 || original!=included)continue;
            int hdr=le(frame,1), handle=hdr&0xfff, pb=(hdr>>12)&3;
            if(pb==1 || (hdr&0xc000)!=0 || le(frame,3)!=included-5)continue;
            int len=le(frame,5), cid=le(frame,7);
            if(len!=included-9)continue;
            if(cid==1) {
                for(int i=9;i+4<=included;) {
                    int code=u(frame[i]), id=u(frame[i+1]), n=le(frame,i+2), k=i+4;
                    if(n>included-k)break;
                    // Classic L2CAP Connection Request/Response: PSM 0x0017 AVCTP control.
                    // Track only incoming destination CID (local endpoint).
                    int requestKey=(handle<<9)|(id<<1)|(rx?1:0);
                    if(code==2 && n==4) {
                        pending.remove(requestKey);
                        if(le(frame,k)==0x17 && pending.size()<4096)
                            pending.put(requestKey,le(frame,k+2));
                    } else if(code==3 && n==8) {
                        int key=(handle<<9)|(id<<1)|(rx?0:1);
                        Integer scid=pending.get(key);
                        int dcid=le(frame,k), sc=le(frame,k+2), result=le(frame,k+4);
                        if(result!=1)pending.remove(key);
                        if(scid!=null && scid==sc && result==0) {
                            int local=rx?sc:dcid;
                            if(local>=0x40 && incomingControl.size()<4096)
                                incomingControl.put((handle<<16)|local,true);
                        }
                    } else if((code==6||code==7)&&n==4) {
                        int local=rx?le(frame,k):le(frame,k+2);
                        if(code==7)local=rx?le(frame,k+2):le(frame,k);
                        incomingControl.remove((handle<<16)|local);
                    }
                    i=k+n;
                }
                continue;
            }
            if(!rx || cid<0x40 || len!=8)continue;
            // AVCTP single COMMAND, PID 0x110e; AV/C CONTROL, PANEL subunit 0,
            // PASS THROUGH 0x7c; operation, zero-length operands.
            if((u(frame[9])&15)!=0 || u(frame[10])!=0x11 || u(frame[11])!=0x0e
                || u(frame[12])!=0 || u(frame[13])!=0x48 || u(frame[14])!=0x7c
                || u(frame[16])!=0)continue;
            int op=u(frame[15]), key=op&127;
            String name;
            switch(key) {
                case 0x48:name="REWIND";break;case 0x49:name="FAST_FORWARD";break;
                case 0x4b:name="NEXT";break;case 0x4c:name="PREVIOUS";break;
                default:continue;
            }
            boolean known=incomingControl.containsKey((handle<<16)|cid);
            if(known)out.verified++;else out.candidates++;
            long delta=ts>=first?(ts-first)/1000:0;
            out.add("Log "+number+" +"+delta+" ms | "+name+" | "+((op&128)==0?"DOWN":"UP")
                +" | "+(known?"AVCTP-Kanal bestätigt":"Signatur unbestätigt"));
        }
    }
}
