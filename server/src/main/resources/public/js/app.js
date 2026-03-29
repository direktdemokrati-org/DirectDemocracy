
let logout_exists = document.getElementById("logout") != null;
if (logout_exists) {
	document.getElementById("logout").addEventListener("click", () => {
		localStorage.removeItem("sessionId");
		window.location.href = "/";
		document.cookie = `session_id=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/`;
	});
}
document.addEventListener("DOMContentLoaded", () => {
	const menuToggle = document.getElementById("menu-toggle");
	const menu = document.getElementById("menu");
	menuToggle.addEventListener("click", () => {
		menu.classList.toggle("menu-open");
		menuToggle.classList.toggle("menu-open")
	});
});

function showConfirmationBox(message, onProceed, onCancel) {
	let confirmationBox = document.getElementById('confirmationBox');
	confirmationBox.classList.remove('hidden');
	confirmationBox.getElementsByTagName('p')[0].innerHTML = message;
	confirmationBox.getElementsByTagName('button')[0].onclick = function () {
		onProceed();
		hideConfirmationBox();
	}
	confirmationBox.getElementsByTagName('button')[1].onclick = function () {
		onCancel();
		hideConfirmationBox();
	}
}
function hideConfirmationBox() {
	document.getElementById('confirmationBox').classList.add('hidden');
}

function setErrorMessage(message) {
	let error_message_box = document.getElementById("error_message_box");
	error_message_box.style.display = "flex";
	error_message_box.innerHTML = message;
	setTimeout(() => {
		error_message_box.style.display = "none";
	}, 3500);
}

function setSuccessMessage(message) {
	let success_message_box = document.getElementById("success_message_box");
	success_message_box.style.display = "flex";
	success_message_box.innerHTML = message;
	setTimeout(() => {
		success_message_box.style.display = "none";
	}, 1800);
}