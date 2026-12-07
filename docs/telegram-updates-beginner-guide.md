# Telegram registration appointments: beginner guide

The Telegram bot lets a person reserve or cancel a **fictional demo appointment** to register for Bharat OneID. They do not need an OneID account or RFID card to try it. The sample times are for learning only and do not reserve a real location.

## Set up the demo bot

1. In Telegram, talk to **@BotFather** and create a bot. Choose a username and copy the token it gives you.
2. Keep that token private. Do not paste it in this chat, commit it to Git, or include it in a screenshot.
3. In the project folder, open the existing `.env` file. If it does not exist, copy `.env.example` and name the copy `.env`.
4. Add both lines to `.env`, replacing the token value:

   ```text
   TELEGRAM_BOT_TOKEN=your-token-from-botfather
   TELEGRAM_APPOINTMENTS_ENABLED=true
   ```

5. Start Docker Desktop. In PowerShell, from the project folder, run:

   ```powershell
   docker compose up --build -d
   docker compose ps
   ```

   Wait until the `app` service is healthy. This passes the token into the app without storing it in the source files. Polling is disabled by default until you set the enable flag.

6. In Telegram, open your new bot's private chat and press **Start**.
7. Send `/slots` to see the fictional sample times. Use `/book D01A` with one of the listed codes, then `/mybooking` to view the reservation. Use `/cancel` to release it.

The sample schedule has two times a day at the fictional **Sample OneID registration desk**, with five spaces per slot. Times display in India time. The bot stores the Telegram chat identifier only while an appointment is active. Canceling removes that link, and expired booking data is deleted after 30 days.

Real appointment centers and times require an authorized appointment source from the organization that operates OneID registration.

## Privacy rules for the bot

- Never ask for Aadhaar, PAN, caste/religion details, identity documents, passwords, or OTPs in Telegram.
- A Telegram chat identifier can be used to deliver the booking confirmation and reminder; explain this before booking and provide a way to cancel.
- Ask for name or phone only if the appointment provider truly requires it, explain why, and keep the retention period short.
- Do not treat a Telegram chat as proof of legal identity. Registration staff must perform the approved in-person identity process.

## Beginner terms

- **Appointment slot**: a sample center and time with limited capacity.
- **Bot**: a Telegram account controlled by a computer program.
- **Telegram chat identifier**: a number Telegram uses to direct a bot message to a specific conversation. It is not a national identity number.
- **Capacity**: how many people can reserve the same slot.
- **Authorized source**: a system whose operator has agreed that Bharat OneID may use its real appointment availability.

## Planned project pieces

- `db/migration/V12__add_registration_appointments.sql` creates the fictional sample schedule and booking tables.
- `appointments/RegistrationAppointmentService.java` checks capacity, limits a Telegram chat to one active booking, and handles cancellations.
- `appointments/TelegramAppointmentBot.java` accepts private-chat `/slots`, `/book`, `/mybooking`, and `/cancel` commands.
- The staff screen and administrator aggregate-count page are later work; they are not implemented yet.

The bot never asks for Aadhaar, PAN, caste/religion details, identity documents, passwords, or OTPs. A Telegram chat is not proof of legal identity. This is not a real registration appointment.

Official Telegram documentation: [Telegram Bot API](https://core.telegram.org/bots/api) and [Telegram bot features](https://core.telegram.org/bots/features).
