async function sendQuestion() {

    let input = document.getElementById("question");

    let question = input.value.trim();

    if (question === "") {
        return;
    }

    let chatBox = document.getElementById("chatBox");

    // User Message
    chatBox.innerHTML +=
        "<div class='message user'><span>" +
        question +
        "</span></div>";

    input.value = "";

    // Loading
    chatBox.innerHTML +=
        "<div class='message ai' id='loading'><span>🤖 Thinking...</span></div>";

    chatBox.scrollTop = chatBox.scrollHeight;

    try {

        let response = await fetch("/classicwms-al/chat/v2", {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                question: question
            })

        });

        let result = await response.json();

        document.getElementById("loading").remove();

        chatBox.innerHTML +=
            "<div class='message ai'><span>" +
            JSON.stringify(result, null, 2) +
            "</span></div>";

    } catch (e) {

        document.getElementById("loading").remove();

        chatBox.innerHTML +=
            "<div class='message ai'><span style='color:red;'>Server Error</span></div>";

    }

    chatBox.scrollTop = chatBox.scrollHeight;
}