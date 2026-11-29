package dev.enodia.spaces.demo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

final class CocoonSession {
    enum Page {
        INTRO, HELP, OVERVIEW, NODES, PAYOUTS, SETTINGS, NAME, WORKER_SETUP, WALLET_SETUP,
        WORKER_DETAILS, REQUIREMENTS, SUCCESS, NODE, RENAME, REMOVE, WALLET, ACTIVITY
    }

    static final class Node {
        String name;
        boolean paused;
        final int location;

        Node(String name, int location) {
            this.name = name;
            this.location = location;
        }
    }

    final List<Node> nodes = new ArrayList<>();
    final Deque<Page> history = new ArrayDeque<>();
    boolean walletConnected = true;
    boolean notifications = true;
    String draft = "";
    Node selected;

    CocoonSession() {
        nodes.add(new Node(null, 1));
        nodes.add(new Node(null, 2));
        resetNavigation();
    }

    Page page() {
        return history.element();
    }

    void open(Page page) {
        history.push(page);
    }

    void tab(Page page) {
        resetNavigation();
        if (page != Page.INTRO) {
            open(page);
        }
    }

    boolean back() {
        if (history.size() <= 1) {
            return false;
        }
        history.pop();
        return true;
    }

    void startConnection(String suggestedName) {
        draft = suggestedName;
        open(Page.NAME);
    }

    void finishConnection() {
        if (page() != Page.WALLET_SETUP) {
            return;
        }
        nodes.add(new Node(draft, 0));
        walletConnected = true;
        tab(Page.SUCCESS);
    }

    void resetNavigation() {
        history.clear();
        open(Page.INTRO);
    }
}
