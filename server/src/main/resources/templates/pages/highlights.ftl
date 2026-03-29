<#list highlights as betank>
    <div class="gap-10">
        <div class="font-medium text-slate-900">${betank.title}</div>
        <div class="text-sm text-slate-500 mt-1">${betank.date}</div>
        <button onclick="remove('${betank.id}')">Ta bort highlight</button>
    </div>
</#list>

<input type="text" id="idInput"/>
<button onclick="addHighlight()"> Lägg till highlight</button> 

<script>
async function remove(betank_id){
    await new Promise(function (resolve, reject) {
        var xhr = new XMLHttpRequest();
        xhr.open('POST', '/api/remove-highlight/' + betank_id, true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.send();
    });

}

async function addHighlight() {
    let betank_id = document.getElementById("idInput").value;
    
    await new Promise(function (resolve, reject) {
        var xhr = new XMLHttpRequest();
        xhr.open('POST', '/api/add-highlight/' + betank_id, true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.send();
    }); 
}
</script>
