function deleteAllContent() {
	return new Promise(function (resolve) {

	const xhr = new XMLHttpRequest();

	// Set up the request
	xhr.open("POST", "/api/remove-all-information");
	xhr.setRequestHeader('Content-Type', 'application/json');
	// Define what happens on successful data submission
	xhr.onload = function() {
        resolve(xhr);
	};

	xhr.send();
	});
}


function deleteAccount() {
    showConfirmationBox("Are you sure you want to delete all information about your account?", async function() {
        deleteAllContent().then(function(response){
            if(response.status == 200) {
                window.location.href="/logout";
                setTimeout(() => {
                    localStorage.removeItem("sessionId");
                    window.location.href = "/";
                    document.cookie = `session_id=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/`;
                    setSuccessMessage("Your account is deleted.");
                }, 1000);
            } else {
                setErrorMessage("Unexpected error occured.");
            }
        })

    }, function() {});
}

