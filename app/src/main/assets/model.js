// Synthetic records only; no networking, packet manipulation, or carrier access.
(function(root){
 const fixtures=[['مطابقة السجلات',200,200],['سجل متأخر (افتراضي)',200,0],['سجل ناقص (افتراضي)',200,120],['خصم مكرر (افتراضي)',200,400],['مطابقة بعد المراجعة',200,200]];
 function run(){return fixtures.map(([name,expected,reported])=>({name,expected,reported,delta:expected-reported,alert:expected!==reported,action:expected===reported?'مطابق':'تعليق التسوية ومراجعة السجل المرجعي',after:expected}));}
 root.BillingLab={run,limit:100000,ttl:30*86400000};
})(typeof module==='object'?module.exports:globalThis);
