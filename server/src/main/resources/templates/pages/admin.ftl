<#include "/layouts/default.ftl" />
<#macro head>
	<style>
	body {
		font-family: 'Inter', sans-serif;
	}

	h1,
	h2,
	h3,
	h4,
	h5,
	h6 {
		font-family: 'Noto Serif', serif;
	}

	.image-container {
		margin: 20px 0;
	}

	.buttons {
		margin-top: 10px;
	}
	</style>
</#macro>
<#macro mainContent>
	<h1 class="text-2xl font-semibold">Bara admins tillåtna</h1>
	<div id="images"></div>
</#macro>
<#macro scripts>
	<#noparse>
    <script src="https://cdn.jsdelivr.net/npm/alpinejs@3.0.0/dist/cdn.min.js" defer></script>
	<script>
	let sessionId = localStorage.getItem("sessionId");
	
	// Handle button clicks
	function handleDecision(imageName, decision) {
		fetch('/api/handle-decision', {
				method: 'POST',
				headers: {
					'Content-Type': 'application/json'
				},
				body: JSON.stringify({
					sessionId,
					imageName,
					decision
				})
			})
			.then(response => response.json())
			.then(data => {
				alert(data.message);
				loadImages(); // Reload the images
			})
			.catch(err => console.error(err));
	}
	// Load images on page load
	</script>
	</#noparse>
</#macro>