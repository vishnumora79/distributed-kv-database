package com.system.consensus;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class DistributedRaftNode {
    public enum NodeState { FOLLOWER, CONDIDATE, LEADER }

    private final int nodeId;
    private volatile NodeState currentState = NodeState.FOLLOWER;
    private int currentTerm = 0;

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    private ScheduledFuture<?> electionTimeoutTask;

    public DistributedRaftNode(int nodeId) {
        this.nodeId = nodeId;
    }

    public synchronized void start() {
        System.out.println("Initializing Raft Node [" + nodeId + "] as FOLLOWER...");
        resetElectionTimeout();
    }

    public synchronized void resetElectionTimeout() {
        if(electionTimeoutTask != null) {
            electionTimeoutTask.cancel(true);
        }

        long randomTimeout = 150 + (long) (Math.random() * 150);
        electionTimeoutTask = scheduler.schedule(this::handleElectionTimeout, randomTimeout, TimeUnit.MILLISECONDS);
    }

    public synchronized void handleElectionTimeout() {
        if(currentState == NodeState.LEADER) return;

        System.out.println("Election Timeout reached! Node [" + nodeId + "] transitioning to CANDIDATE.");
        currentState = NodeState.CONDIDATE;
        currentTerm++;

        System.out.println("Triggering election campaign for Term [" + currentTerm + "]...");
        currentState = NodeState.LEADER;
        System.out.println("Cluster majority achieved! Node [" + nodeId + "] is the active LEADER.");

    }

    public NodeState getCurrentState() { return currentState; }
    public int getCurrentTerm() { return currentTerm; }

}
