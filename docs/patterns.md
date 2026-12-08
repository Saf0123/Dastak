# Design Patterns in Dastak

This document describes the six GoF design patterns implemented in `com.dastak.app` (plus `Facade` and `Adapter` used across controllers and `RecyclerView`s).

## Summary

| Pattern | Where it is used | Problem it solves |
| :--- | :--- | :--- |
| **State** | `com.dastak.app.state.*`, `Student.getState()`, `CurrentUser`, `CommunityController`, `ChatController`, `ForumController` | Replaces scattered `verified` / `VerificationStatus` / `AccountStatus` `if`/`switch` checks with explicit per-state permission objects and messages. |
| **Observer** | `MessageObserver`, `ConversationSubject`, `ConversationRegistry`, `ChatFragment`, `ChatListFragment` | Shares a single Firestore snapshot listener per conversation across multiple screens and cleans it up when the last observer detaches. |
| **Strategy** | `AnswerSort`, `AcceptedFirstSort`, `MostUpvotedSort`, `NewestSort`, `QuestionDetailsFragment` | Lets the user swap Q&A answer-sorting algorithms at runtime without branching inside the Fragment or adapter. |
| **Proxy** | `ResourceRepository`, `ResourceController`, `CachingResourceProxy`, `ResourceHubFragment`, `ResourceListFragment`, `ArticleDetailsFragment` | Caches resource guides per `country + category` and by `articleId` for 10 minutes to avoid redundant Firestore reads across Resource screens. |
| **Singleton** | `AuthController`, `ProfileController`, `ForumController`, `ResourceController`, `CachingResourceProxy`, `ConversationRegistry` | Ensures one shared controller/registry instance across screens, preserving shared caches, login rate-limit counters, and active listeners. |
| **Factory** | `UserMapper.fromDocument`, `AccountStates.from` | Centralizes polymorphic object creation (`Student` vs `Administrator`, and concrete `AccountState` objects) from Firestore/enum values. |

---

## 1. State Pattern (Account Permissions)

- **Real problem in Dastak:** Whether a student can browse, join groups, send chat messages, post questions, answer/vote, or submit reports depends on both `VerificationStatus` (`UNVERIFIED`, `PENDING`, `VERIFIED`, `REJECTED`) and `AccountStatus` (`ACTIVE`, `SUSPENDED`). Checking booleans and enums in every controller duplicated rules, missed `SUSPENDED` overrides, and produced inconsistent error messages.
- **Pattern:** Behavioral **State** pattern — each account state is an object implementing `AccountState`, encapsulating permission flags and its restriction `message()`.
- **Participants:**
  - **Context:** `Student` (`app/src/main/java/com/dastak/app/model/Student.java` via `getState()`), `CurrentUser`, `CommunityController`, `ChatController`, `ForumController`
  - **State:** `AccountState` (`app/src/main/java/com/dastak/app/state/AccountState.java`)
  - **ConcreteStates:** `UnverifiedState`, `PendingState`, `VerifiedState`, `RejectedState`, `SuspendedState`

```mermaid
classDiagram
    class AccountState {
        <<interface>>
        +canBrowse() boolean
        +canJoinGroup() boolean
        +canSendMessage() boolean
        +canPostQuestion() boolean
        +canAnswer() boolean
        +canReport() boolean
        +message() String
    }
    class UnverifiedState
    class PendingState
    class VerifiedState
    class RejectedState
    class SuspendedState
    class Student {
        +getState() AccountState
    }
    AccountState <|.. UnverifiedState
    AccountState <|.. PendingState
    AccountState <|.. VerifiedState
    AccountState <|.. RejectedState
    AccountState <|.. SuspendedState
    Student --> AccountState
```

- **Code excerpt** (`app/src/main/java/com/dastak/app/community/CommunityController.java`):
```java
if (!me.state.canJoinGroup()) {
    cb.onError(me.state.message());
    return;
}
```
- **Benefits & trade-offs:** Adding a new state or changing a permission affects only one small class instead of every controller; UI receives a consistent reason string. Trade-off: adds 7 small classes and still requires Firestore security rules on the server as the authoritative enforcement boundary.

---

## 2. Observer Pattern (Real-Time Chat)

- **Real problem in Dastak:** `ChatFragment` and `ChatListFragment` previously created separate `ChatController` instances, so opening listeners independently on the same conversation would double Firestore reads and risk out-of-sync UI state.
- **Pattern:** Behavioral **Observer** pattern paired with a singleton registry (`ConversationRegistry`) and a `CopyOnWriteArrayList` of observers.
- **Participants:**
  - **Subject:** `ConversationSubject` (`app/src/main/java/com/dastak/app/chat/ConversationSubject.java`)
  - **Subject Registry:** `ConversationRegistry` (`app/src/main/java/com/dastak/app/chat/ConversationRegistry.java`)
  - **Observer:** `MessageObserver` (`app/src/main/java/com/dastak/app/chat/MessageObserver.java`)
  - **ConcreteObservers:** `ChatFragment`, `ChatListFragment`

```mermaid
classDiagram
    class MessageObserver {
        <<interface>>
        +onMessagesChanged(List~Message~)
        +onError(String)
    }
    class ConversationSubject {
        -CopyOnWriteArrayList~MessageObserver~ observers
        -List~Message~ latestMessages
        +attach(MessageObserver)
        +detach(MessageObserver)
    }
    class ConversationRegistry {
        +getInstance() ConversationRegistry
        +get(String type, String id) ConversationSubject
    }
    class ChatFragment
    class ChatListFragment
    ConversationRegistry --> ConversationSubject
    ConversationSubject o-- MessageObserver
    MessageObserver <|.. ChatFragment
    MessageObserver <|.. ChatListFragment
```

- **Code excerpt** (`app/src/main/java/com/dastak/app/chat/ChatFragment.java`):
```java
subject = ConversationRegistry.getInstance().get(convType, convId);
subject.attach(this);
```
- **Benefits & trade-offs:** Guarantees at most one active Firestore snapshot listener per conversation regardless of how many screens observe it, immediately serves the latest list to late-attaching observers, and tears down the listener automatically when the last observer detaches. Trade-off: `ConversationSubject` holds the last 50 messages in memory while at least one observer is attached.

---

## 3. Strategy Pattern (Answer Sorting)

- **Real problem in Dastak:** Students viewing a Q&A thread want to reorder answers dynamically (`Accepted first`, `Most upvoted`, `Newest`) without embedding sorting branches in the UI or re-querying Firestore.
- **Pattern:** Behavioral **Strategy** pattern — `QuestionDetailsFragment` holds an `AnswerSort` reference and swaps concrete strategies at runtime when the user taps a sort chip.
- **Participants:**
  - **Strategy:** `AnswerSort` (`app/src/main/java/com/dastak/app/controller/AnswerSort.java`)
  - **ConcreteStrategies:** `AcceptedFirstSort`, `MostUpvotedSort`, `NewestSort`
  - **Context:** `QuestionDetailsFragment` (`app/src/main/java/com/dastak/app/ui/QuestionDetailsFragment.java`)

```mermaid
classDiagram
    class AnswerSort {
        <<interface>>
        +sort(List~Answer~) List~Answer~
    }
    class AcceptedFirstSort
    class MostUpvotedSort
    class NewestSort
    class QuestionDetailsFragment {
        -AnswerSort sortStrategy
    }
    AnswerSort <|.. AcceptedFirstSort
    AnswerSort <|.. MostUpvotedSort
    AnswerSort <|.. NewestSort
    QuestionDetailsFragment --> AnswerSort
```

- **Code excerpt** (`app/src/main/java/com/dastak/app/ui/QuestionDetailsFragment.java`):
```java
if (id == R.id.chip_sort_upvotes) sortStrategy = new MostUpvotedSort();
else if (id == R.id.chip_sort_newest) sortStrategy = new NewestSort();
else sortStrategy = new AcceptedFirstSort();
renderSortedAnswers();
```
- **Benefits & trade-offs:** Zero Firestore re-queries or composite indexes needed when switching sort modes; new sort orders can be added without modifying `AnswerAdapter`. Trade-off: assumes all answers for one question fit comfortably in memory for client-side sorting.

---

## 4. Proxy Pattern (Resource Guide Caching)

- **Real problem in Dastak:** Navigating `ResourceHubFragment` → `ResourceListFragment` → `ArticleDetailsFragment` repeatedly requests guides for the same country and category, causing redundant Firestore reads and slower transitions.
- **Pattern:** Structural **Proxy** pattern — `CachingResourceProxy` implements the same `ResourceRepository` interface as `ResourceController`, serving cached results within a 10-minute TTL before delegating to `ResourceController`.
- **Participants:**
  - **Subject:** `ResourceRepository` (`app/src/main/java/com/dastak/app/controller/ResourceRepository.java`)
  - **RealSubject:** `ResourceController` (`app/src/main/java/com/dastak/app/controller/ResourceController.java`)
  - **Proxy:** `CachingResourceProxy` (`app/src/main/java/com/dastak/app/controller/CachingResourceProxy.java`)
  - **Clients:** `ResourceHubFragment`, `ResourceListFragment`, `ArticleDetailsFragment`

```mermaid
classDiagram
    class ResourceRepository {
        <<interface>>
        +searchArticles(String, String, String, Callback)
        +getArticle(String, Callback)
    }
    class ResourceController
    class CachingResourceProxy {
        -ResourceController realSubject
        +invalidate()
    }
    ResourceRepository <|.. ResourceController
    ResourceRepository <|.. CachingResourceProxy
    CachingResourceProxy --> ResourceController
```

- **Code excerpt** (`app/src/main/java/com/dastak/app/controller/CachingResourceProxy.java`):
```java
CacheEntry exact = listCache.get(exactKey);
if (exact != null && exact.isFresh(now)) {
    cachedBase = exact.items;
}
```
- **Benefits & trade-offs:** Resource Hub populates the country cache so opening categories and individual articles avoids extra Firestore reads, and `ResourceController.publishArticle` calls `invalidate()` to prevent stale admin views. Trade-off: edits made directly in the Firebase Console can remain cached for up to 10 minutes.

---

## 5. Singleton Pattern (Controllers & Registry)

- **Real problem in Dastak:** Controllers hold shared state (failed login attempt lockouts in `AuthController`, shared Firestore cache in `CachingResourceProxy`, active listeners in `ConversationRegistry`) that would diverge if every Activity/Fragment instantiated its own copy.
- **Pattern:** Creational **Singleton** pattern (`private` constructor, `private static instance`, `public static synchronized getInstance()`).
- **Participants:**
  - **Singletons:** `AuthController`, `ProfileController`, `ForumController`, `ResourceController`, `CachingResourceProxy`, `ConversationRegistry`
  - **Clients:** All Activities and Fragments (`LoginActivity`, `SplashActivity`, `HomeFragment`, `QuestionsListFragment`, `ResourceHubFragment`, `ChatFragment`, `ChatListFragment`, etc.)

```mermaid
classDiagram
    class AuthController {
        -static AuthController instance
        -AuthController()
        +static getInstance() AuthController
    }
    class ForumController {
        -static ForumController instance
        -ForumController()
        +static getInstance() ForumController
    }
    class ResourceController {
        -static ResourceController instance
        -ResourceController()
        +static getInstance() ResourceController
    }
```

- **Code excerpt** (`app/src/main/java/com/dastak/app/controller/AuthController.java`):
```java
private AuthController() { }

public static synchronized AuthController getInstance() {
    if (instance == null) instance = new AuthController();
    return instance;
}
```
- **Benefits & trade-offs:** Guarantees consistent in-memory state across screens without passing controller instances through `Intent` or `Bundle` arguments. Trade-off: global state makes direct JVM unit testing harder unless dependencies are injectable (which is why `ConversationSubject` also accepts a `MessageSource` interface for testing).

---

## 6. Factory Pattern (`UserMapper` & `AccountStates`)

- **Real problem in Dastak:** Firestore `"users"` documents represent either a `Student` or an `Administrator`, and student status fields (`VerificationStatus`, `AccountStatus`) map to five concrete `AccountState` permission objects. Keeping construction logic out of controllers and UI avoids duplicated `if/switch` branching.
- **Pattern:** Creational **Simple Factory** pattern.
- **Participants:**
  - **Factory 1:** `UserMapper` (`app/src/main/java/com/dastak/app/model/UserMapper.java`, `fromDocument(DocumentSnapshot, String)`) creating `Student` or `Administrator` (abstract product `User`)
  - **Factory 2:** `AccountStates` (`app/src/main/java/com/dastak/app/state/AccountStates.java`, `from(VerificationStatus, AccountStatus)`) creating concrete `AccountState` implementations

```mermaid
classDiagram
    class UserMapper {
        +static fromDocument(DocumentSnapshot, String) User
    }
    class User {
        <<abstract>>
    }
    class Student
    class Administrator
    User <|-- Student
    User <|-- Administrator
    UserMapper ..> Student : creates
    UserMapper ..> Administrator : creates

    class AccountStates {
        +static from(VerificationStatus, AccountStatus) AccountState
    }
    AccountStates ..> AccountState : creates
```

- **Code excerpt** (`app/src/main/java/com/dastak/app/model/UserMapper.java`):
```java
if ("ADMIN".equals(role)) {
    List<String> perms = (List<String>) d.get("permissions");
    return new Administrator(d.getId(), name, email, status, created,
            perms == null ? new ArrayList<String>() : perms);
}
return new Student(...);
```
- **Benefits & trade-offs:** Keeps role parsing and status-precedence rules (`SUSPENDED` overrides verification status) in single, testable locations. Trade-off: adding a new `User` subtype or `AccountState` requires updating the factory branch.
