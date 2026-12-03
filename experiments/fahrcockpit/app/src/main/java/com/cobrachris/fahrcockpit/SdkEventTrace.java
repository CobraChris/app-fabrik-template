package com.cobrachris.fahrcockpit;

import java.util.ArrayDeque;

/** Bounded, fixed-enum-only evidence, no coordinates, messages or identity. */
final class SdkEventTrace {
    enum Event {SDK_READY,ROUTE_REQUEST,START_GUIDANCE,GUIDANCE_STARTED,ROUTE_RESULT_FAILURE,
        ROUTE_EXCEPTION,ARRIVAL,STOP_GUIDANCE,RESUME,PAUSE,PROGRESS}
    static final int CAPACITY=24;
    private final ArrayDeque<String> records=new ArrayDeque<>();
    synchronized void mark(Event event,long elapsed){
        if(event==null||elapsed<0)return;
        if(records.size()==CAPACITY)records.removeFirst();
        records.addLast(elapsed+" ms | "+event.name());
    }
    synchronized String report(){
        StringBuilder s=new StringBuilder("Letzte SDK-Grenzereignisse (Prozesszeit; keine Ursachenfeststellung):\n");
        for(String record:records)s.append(record).append('\n');
        return s.toString();
    }
}
