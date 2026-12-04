# CyberSafe Campus - DSA Edition (Java)

Data Structures (Java) Semester Project, Fall 2026 - Instructor: Mr. Muhammad Saleem
Student: Shiza Faisal | DUET, BS Computer Science

A Java console version of the CyberSafe web app (cyberbullying and harassment reporting for
university students). Cases are triaged with data structures and an AI service helps users.

## Run
    ./run.sh          (Linux / Mac)       run.bat   (Windows)
Needs JDK 17 or newer. No external libraries.

Logins:  admin@cybersafe.pk / Admin@123   |   demo user: ayesha@gmail.com / demo123   (or register)

### Optional: real AI (Google Gemini)
    export GEMINI_API_KEY=your_key        (Windows: set GEMINI_API_KEY=your_key)
If the key is missing or the request fails, a built-in keyword engine answers instead,
so the demo never breaks.

## Where each data structure is used
| Data structure | Class | Used for | Cost |
|---|---|---|---|
| Priority Queue (binary max-heap) | `ds/MaxHeap` | Triage queue: the most urgent case is handled first | insert / extractMax O(log n) |
| BST | `ds/BST` | Case register keyed by reference: find, delete (withdraw), sorted listing | avg O(log n) |
| Stack (linked) | `ds/LinkedStack` | Undo of admin changes + audit log (newest first) | push / pop O(1) |
| Circular Queue (array) | `ds/CircularQueue` | Fixed-size alert inbox per user (keeps latest 8) | enqueue / dequeue O(1) |
| Graph (adjacency list) | `ds/Graph`, `service/ReferralGraph` | Escalation routes between offices; BFS = fewest steps, Dijkstra = lowest effort | O(V+E), O((V+E) log V) |

All five are written from scratch (no `java.util` collections for the structures themselves).

## Priority score (decides queue order)
    score = severity x 100 + case type weight x 10 + 15 if ongoing + 10 if accused is a teacher/staff
Ties are broken by arrival order (older case first).

## AI features
1. **Complaint classification:** the student writes what happened; AI suggests the case type and severity plus a one-line summary.
2. **Help chat:** supportive, practical guidance (self-harm messages get a safety response).
Both are in `service/AIService.java`.

## Features carried over from the web app
14 case types with advice, severity, statuses (submitted, under_review, forwarded_to_NCCIA, resolved, closed),
case tracking, withdraw, admin notes and NCCIA complaint number, alerts, audit log, risk check,
safety guide, campus support offices, emergency helplines, role based login (user / admin).

## OOP used
Encapsulation (`User`, `CaseFile`), enums with fields (`CaseType`, `Severity`, `Status`), generics
(`MaxHeap<T>`, `BST<V>`, `LinkedStack<T>`, `CircularQueue<T>`), records, separation into packages
(`ds`, `model`, `service`), and a manager class (`CaseManager`) that coordinates the structures.

## Viva notes
- Why a heap and not a sorted list? Insert is O(log n) instead of O(n); we only ever need the max.
- Why random references? Sequential keys would make the BST a linked list (height n). Random keys keep it shallow; the dashboard shows the tree height.
- Lazy deletion: a withdrawn or already-processed case may still sit inside the heap; `processNext` skips it when it surfaces.
- Undo: popping the stack restores the old status, and a case undone back to `submitted` is re-inserted into the heap.
- Circular queue: when full, `enqueueOverwrite` drops the oldest alert, so memory stays fixed.
