/* Each chart also has a keyboard-accessible, exact-value table. */
(() => {
  'use strict';
  const palette = ['#196458','#d8a450','#477da2','#986a88','#a85d4d','#6e8641','#537276','#9f773e'];
  for (const canvas of document.querySelectorAll('canvas[data-chart]')) {
    const labels = JSON.parse(canvas.dataset.labels);
    const values = JSON.parse(canvas.dataset.values);
    const title = canvas.getAttribute('aria-label');
    const box = canvas.parentElement;
    const details = document.createElement('details');
    const summary = document.createElement('summary');
    summary.textContent = 'View figures';
    const table = document.createElement('table');
    table.className = 'table table-sm mt-2';
    table.setAttribute('aria-label',title);
    const body = table.createTBody();
    labels.forEach((label,i) => {
      const row = body.insertRow();
      const key = document.createElement('th');
      key.scope = 'row';
      key.textContent = label;
      row.append(key);
      const value = row.insertCell();
      value.className = 'text-end';
      value.textContent = values[i].toLocaleString('en-US',{maximumFractionDigits: 2});
    });
    details.append(summary,table);
    box.after(details);
    const type = canvas.dataset.chart;
    const donut = type === 'doughnut';
    if (!window.Chart) {
      box.hidden = true;
      details.open = true;
      continue;
    }
    new window.Chart(canvas,{
      type,
      data:{labels,datasets:[{
        label:title, data:values, backgroundColor:donut ? palette : '#236f60',
        borderColor:donut ? '#ffffff' : '#18574e', borderWidth:donut || type === 'line' ? 2 : 0,
        borderRadius:type === 'bar' ? 5 : 0, maxBarThickness:42, tension:0.25
      }]},
      options:{
        responsive:true, maintainAspectRatio:false,
        animation:matchMedia('(prefers-reduced-motion: reduce)').matches ? false : {duration:360},
        plugins:{legend:{display:donut,position:'bottom',labels:{usePointStyle:true,boxWidth:9,padding:16}}},
        scales:donut ? {} : {y:{beginAtZero:true,grid:{color:'#e4ebe6'}},x:{grid:{display:false}}}
      }
    });
  }
})();
