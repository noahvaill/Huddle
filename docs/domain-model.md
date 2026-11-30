# Huddle Domain Model

This is the domain model for the Sprint A stories (ID004, ID005, ID006, ID007, ID008, ID009 and ID010) and the Sprint B account stories (ID001 Create Account, ID002 Log In, ID011 Reset Password, ID012 Log Out, ID013 Edit Profile, ID014 Set Skill Level). It is based on the scenarios in our feature files and will be updated during the sprint if needed.


```mermaid
---
config:
  class:
    hideEmptyMembersBox: true
---
classDiagram
    class Sport {
        name : String
        maxPlayers : Integer
    }
    class Court {
        name : String
    }
    class TimeSlot {
        date : Date
        startTime : Time
        endTime : Time
        status : TimeSlotStatus
    }
    class User {
        name : String
    }
    class Account {
        email : String
        password : String
        role : Role
    }
    class SportSkill {
        level : SkillLevel
    }
    class Session {
        device : String
    }
    class PasswordResetLink {
        token : String
        expiresAt : DateTime
        used : Boolean
    }
    class Notification {
        message : String
    }
    class GameRequest {
        groupSize : Integer
        spotsRemaining : Integer
        status : GameRequestStatus
    }
    class Role {
        <<enumeration>>
        Student
        Staff
        FacilityAdministrator
    }
    class SkillLevel {
        <<enumeration>>
        Beginner
        Intermediate
        Advanced
    }
    class TimeSlotStatus {
        <<enumeration>>
        Available
        Booked
    }
    class GameRequestStatus {
        <<enumeration>>
        Open
        Confirmed
        Cancelled
    }

    Sport "1" -- "0..*" Court : is for
    Court "1" -- "0..*" TimeSlot : has
    Account "0..1 bookedBy" -- "0..*" TimeSlot : books
    TimeSlot "1" -- "0..*" GameRequest : is for
    User "1" -- "0..1" Account : has
    Account "1" -- "0..*" Session : is logged in with
    Account "1" -- "0..*" PasswordResetLink : is reset with
    Account "1" -- "0..*" SportSkill : plays at
    SportSkill "0..*" -- "1" Sport : is for
    User "1 recipient" -- "0..* notifications" Notification
    User "1 creator" -- "0..* createdRequests" GameRequest
    User "1..* participants" -- "0..* joinedRequests" GameRequest

    note for GameRequest "The creator is always a participant<br>and cannot withdraw (ID008).<br>Only the creator can cancel (ID009)"
    note for SportSkill "At most one per sport for an account.<br>Setting it again replaces the old level (ID014)"
    note for Account "Only an account with the Facility Administrator<br>role can book a time slot directly"
```

Association names read: a Court *is for* a Sport, a Court *has* TimeSlots, an Account *books* TimeSlots, a GameRequest *is for* a TimeSlot, a User *has* an Account, an Account *is logged in with* a Session, an Account *is reset with* PasswordResetLinks, an Account *plays at* SportSkills and a SportSkill *is for* a Sport.

## Classes

- **Sport**: a sport offered in Huddle. maxPlayers is the max number of players in one game (Squash 2, Badminton 4, Basketball 10).
- **Court**: a court for one sport (e.g. Squash Court 1).
- **TimeSlot**: a period on a court. Its status is Available or Booked.
- **GameRequest**: a game posted by a user for a time slot. groupSize is the number of players the creator brings and spotsRemaining is how many more players are needed.
- **User**: a Huddle user, identified by name. A user can create game requests and join other users' game requests, and receives notifications.
- **Account**: the registered account of a user (ID001). The email is a McGill address (@mail.mcgill.ca for students, @mcgill.ca for staff), unique in any case. The password can be changed with a reset link (ID011), or by the account holder after giving the current password (ID013). The name can also be changed (ID013); since two accounts can have the same name, an account is identified by its email.
- **Role**: what an account can do. A new @mail.mcgill.ca account is a Student and a new @mcgill.ca account is Staff. A Facility Administrator can book time slots directly and publish time slots (ID003).
- **SportSkill**: the skill level a user has set for one sport they play (ID014), so other players know their level before they join or accept a game with them. An account has at most one SportSkill per sport: setting a level for a sport that already has one replaces it. A sport that is not offered, or a level that is not offered, is refused and nothing is saved. It belongs to the Account rather than the User, because the User record is replaced when the name changes (ID013) and the levels must be kept.
- **SkillLevel**: the levels a user can choose for a sport: Beginner, Intermediate or Advanced.
- **Session**: the active session started when an account logs in with its email and password (ID002). It carries the account's role. An account can be logged in on several devices, with one session per device. Logging in again on the same device replaces its session, and logging out on a device ends only that device's session (ID012).
- **PasswordResetLink**: a link sent by email to reset an account's password (ID011). It expires at expiresAt and can be used only once, after which it is Used. A request for an email without an account creates no link, but gives the same message.
- **Notification**: a message sent to a user, e.g. when their game is cancelled because its time slot was booked, or when the creator cancels a game they joined.
- **TimeSlotStatus**: Available, or Booked once a game is confirmed or an administrator books the slot. A Booked slot goes back to Available when its confirmed game is cancelled.
- **GameRequestStatus**: Open while spots remain, Confirmed when the last spot is filled, Cancelled when the time slot is no longer available or the creator cancels the game. A Confirmed game goes back to Open when a participant withdraws. A cancelled game keeps its participants.
