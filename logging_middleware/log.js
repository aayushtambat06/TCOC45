import axios from "axios";

const TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJNYXBDbGFpbXMiOnsiYXVkIjoiaHR0cDovLzIwLjI0NC41Ni4xNDQvZXZhbHVhdGlvbi1zZXJ2aWNlIiwiZW1haWwiOiJ0YW1iYXRhYXl1c2hAZ21haWwuY29tIiwiZXhwIjoxNzc5MTAxMjE5LCJpYXQiOjE3NzkxMDAzMTksImlzcyI6IkFmZm9yZCBNZWRpY2FsIFRlY2hub2xvZ2llcyBQcml2YXRlIExpbWl0ZWQiLCJqdGkiOiI1NjIyZGZhZS0yMjg3LTQ1ZjQtYmZjYi0wYjI3MDcyMDNhMzIiLCJsb2NhbGUiOiJlbi1JTiIsIm5hbWUiOiJhYXl1c2ggdGFtYmF0Iiwic3ViIjoiZTM2ZjVjMzgtNzNjMy00NmI2LTg3NzktMmEzM2QwNmYwNjhkIn0sImVtYWlsIjoidGFtYmF0YWF5dXNoQGdtYWlsLmNvbSIsIm5hbWUiOiJhYXl1c2ggdGFtYmF0Iiwicm9sbE5vIjoidGNvYzQ1IiwiYWNjZXNzQ29kZSI6ImZ6RVFTUSIsImNsaWVudElEIjoiZTM2ZjVjMzgtNzNjMy00NmI2LTg3NzktMmEzM2QwNmYwNjhkIiwiY2xpZW50U2VjcmV0IjoidURTdndQbnBTRlpLUFpoZSJ9.t162QT2Nd5anEM813T23WqEh9VWOYHbuu9-E0P1IQpQ";

async function Log(stack, level, packageName, message) {
    try {
        const response = await axios.post(
            "http://4.224.186.213/evaluation-service/logs",
            {
                stack: stack,
                level: level,
                package: packageName,
                message: message
            },
            {
                headers: {
                    Authorization: `Bearer ${TOKEN}`

                }
            }

        );
        console.log("Log Created:");
        console.log(response.data);
    } catch (error) {
        console.log("Error:");
        if (error.response) {
            console.log(error.response.data);
        } else {
            console.log(error.message);
        }
    }
}



Log(
   "backend",
   "info",
   "service",
   "Completed Stage 1 - REST API Design"
);

Log(
   "backend",
   "info",
   "service",
   "Completed Stage 2 - Database Design"
);

Log(
   "backend",
   "info",
   "service",
   "Completed Stage 3 - Query Optimization"
);

Log(
   "backend",
   "info",
   "service",
   "Completed Stage 4 "
);

Log(
   "backend",
   "info",
   "service",
   "Completed Stage 5 "
);
