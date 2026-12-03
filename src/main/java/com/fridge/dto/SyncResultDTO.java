package com.fridge.dto;

/** Result of one synchronization run. */
public class SyncResultDTO {

    private int apiTotal;   // total_count reported by the API
    private int saved;      // recipes inserted or updated
    private int failed;     // recipes skipped because of an error
    private long elapsedMillis;
    private int storedBefore;      // recipes that were already in the database before this run
    private int incompleteRanges;  // API ranges that still looked incomplete after all retries

    public void addSaved(int count) {
        this.saved += count;
    }

    public void addFailed(int count) {
        this.failed += count;
    }

    /** Number of recipes handled (saved + failed). */
    public int getTotal() {
        return saved + failed;
    }

    public int getApiTotal() {
        return apiTotal;
    }

    public void setApiTotal(int apiTotal) {
        this.apiTotal = apiTotal;
    }

    public int getSaved() {
        return saved;
    }

    public int getFailed() {
        return failed;
    }

    public int getStoredBefore() {
        return storedBefore;
    }

    public void setStoredBefore(int storedBefore) {
        this.storedBefore = storedBefore;
    }

    public int getIncompleteRanges() {
        return incompleteRanges;
    }

    public void addIncompleteRange() {
        this.incompleteRanges++;
    }

    /** True when the API reported fewer recipes than we already store (a sign of a partial answer). */
    public boolean isApiShortfall() {
        return apiTotal < storedBefore;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public void setElapsedMillis(long elapsedMillis) {
        this.elapsedMillis = elapsedMillis;
    }
}
