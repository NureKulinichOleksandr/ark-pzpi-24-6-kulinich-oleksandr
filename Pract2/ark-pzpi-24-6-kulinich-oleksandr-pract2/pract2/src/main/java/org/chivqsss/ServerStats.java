package org.chivqsss;

//public class ServerStats {
//    private int errorCount;
//
//    public void addError() {
//        errorCount++;
//    }
//
//    public int getErrorCount() {
//        int result = errorCount;
//        errorCount = 0;
//        return result;
//    }
//}
//// використання
//System.out.println("Errors: " + stats.getErrorCount());
//
//if (stats.getErrorCount() > 10) { //тут уже завжди 0
//    System.out.println("Too many errors");
//}

public class ServerStats {
    private int errorCount;

    public void addError() {
        errorCount++;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public void resetErrorCount() {
        errorCount = 0;
    }
}
// використання
 System.out.println("Errors: " + stats.getErrorCount());

 if (stats.getErrorCount() > 10) {
     System.out.println("Too many errors");
 }

 stats.resetErrorCount();