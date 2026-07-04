Tic Tac Toe API

requirement: jarkarta servlet 6.0.0 and tomcat 10 and up

Base URL:
http://localhost:8080/game

All requests use:
POST
Content-Type: text/plain
All responses are plain text.
--------------------------------------------------

POST /init
Creates a new empty board.
Request:
(no body)
Response:
0:0,0,0,0,0,0,0,0,0
Status:
0 = game continues

Board values:
0 = empty
1 = human
2 = bot

Initialize board

curl -X POST http://localhost:8080/game/init \
-H "Content-Type: text/plain" \
-d ""

Expected:
0:0,0,0,0,0,0,0,0,0
--------------------------------------------------

POST /move

Human makes a move, then bot automatically makes its move.
Request format:

<position>:<board>

Example:
5:0,0,0,0,0,0,0,0,0

Board:
9 comma-separated values
0 = empty
1 = human
2 = bot

Response:
<status>:<board>

Status codes:
0  = game continues
1  = human wins
2  = draw
3  = bot wins
-1 = error

Error format

-1:<message>

Examples:

-1:Invalid position
-1:Cell 5 is already occupied
-1:Malformed request
-1:Board must have 9 cells, got 3


Examples: 
Play center

curl -X POST http://localhost:8080/game/move \
-H "Content-Type: text/plain" \
-d "5:0,0,0,0,0,0,0,0,0"

Expected (example):
0:0,0,0,0,1,0,0,0,2

Occupied cell

curl -X POST http://localhost:8080/game/move \
-H "Content-Type: text/plain" \
-d "5:0,0,1,2,1,0,0,0,2"

Expected:
-1:Cell 5 is already occupied

