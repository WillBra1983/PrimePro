package com.primeprofast.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Random;

public final class IntervalReportChunksTest {
    private static byte[] digest(Path file) throws Exception {
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=Files.newInputStream(file)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)md.update(b,0,n);}
        return md.digest();
    }
    private static void check(Path file, boolean random) throws Exception {
        MessageDigest sum=MessageDigest.getInstance("SHA-256");
        long bytes=0;
        try(RandomAccessFile f=new RandomAccessFile(file.toFile(),"r")){
            int n=IntervalReportChunks.count(f);
            for(int row=0;row<n;row++){
                String part=IntervalReportChunks.read(f,row);
                byte[] b=part.getBytes(StandardCharsets.UTF_8);sum.update(b);bytes+=b.length;
                if(row<n-1&&!part.isEmpty()&&!Character.isWhitespace(part.charAt(part.length()-1)))throw new AssertionError("split token "+row);
            }
            if(bytes!=f.length()||!MessageDigest.isEqual(sum.digest(),digest(file)))throw new AssertionError("changed or lost bytes");
            if(random){Random rnd=new Random(7643);for(int i=0;i<512;i++){int row=rnd.nextInt(n);String part=IntervalReportChunks.read(f,row);long start=IntervalReportChunks.boundary(f,(long)row*IntervalReportChunks.BYTES),end=IntervalReportChunks.boundary(f,((long)row+1)*IntervalReportChunks.BYTES);if(part.getBytes(StandardCharsets.UTF_8).length!=end-start)throw new AssertionError("random access");}}
            System.out.println("PASS bytes="+bytes+" rows="+n);
        }
    }
    public static void main(String[] args) throws Exception {
        Path path=Paths.get(args[0]);Files.createDirectories(path.getParent());
        try {
            for(String text:new String[]{"","2 3 5 7 11", "Números primos — relatório\n"+"2 3 5 7 11 ".repeat(1200), "7 ".repeat(2048), "2 3 5 7 ".repeat(1024)+"11", "1".repeat(4095)+"\n29 31 37"}){
                Files.writeString(path,text,StandardCharsets.UTF_8);check(path,true);
            }
            // Same token count and order of size as the 100-million report.
            try(BufferedWriter w=Files.newBufferedWriter(path,StandardCharsets.UTF_8)){
                w.write("Tempo: 0.455 segundos\nTotal de primos encontrados: 5761455\nNúmeros primos:\n");
                for(int i=0;i<5761455;i++){if(i>0)w.write(' ');w.write(Integer.toString(10000001+i*13));if((i+1)%16==0)w.write('\n');}
            }
            check(path,true);
            Path moved=path.resolveSibling("interval-scroll-saved.txt");
            Files.move(path,moved,StandardCopyOption.REPLACE_EXISTING);
            try{check(moved,true);}finally{Files.deleteIfExists(moved);}
        }finally{Files.deleteIfExists(path);}
    }
}
