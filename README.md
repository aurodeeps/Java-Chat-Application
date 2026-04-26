# Java Chat Application

This project is a simple desktop chat application written in Java with no external dependencies.

## What's included

- `ChatServer`: a Swing window that starts a socket server on port `5050`
- `ChatServerCore`: the socket server engine, also runnable from the command line
- `ChatClient`: a Swing client that connects to the server and sends messages
- Multi-client support on the same machine
- A connected-user sidebar and basic join/leave system messages
- Optional `--auto-start` flag for the server

## Run it

1. Double-click `run-server.bat`
2. Double-click `run-client.bat`
3. Launch `run-client.bat` again for each additional chat user

## Manual commands

```powershell
javac -d out src\chatapp\ChatServer.java src\chatapp\ChatClient.java
java -cp out chatapp.ChatServer
java -cp out chatapp.ChatClient
java -cp out chatapp.ChatServer --auto-start
java -cp out chatapp.ChatServerCore
```

## Notes

- The server listens on `localhost:5050`
- Each username must be unique while connected
- This version is aimed at learning sockets, threading, and GUI basics
