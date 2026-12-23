import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import { resolve,extname } from 'node:path';

const root=resolve('dist/acquereur/browser');
const types={'.html':'text/html','.css':'text/css','.js':'text/javascript','.woff2':'font/woff2','.svg':'image/svg+xml','.json':'application/json'};
createServer(async(req,res)=>{
  const uri=new URL(req.url,'http://localhost').pathname;
  const file=resolve(root,extname(uri)?'.'+uri:'index.html');
  if(!file.startsWith(root+'/')||uri.startsWith('/api/'))return res.writeHead(404).end();
  try{
    const data=await readFile(file);
    res.writeHead(200,{'Content-Type':types[extname(file)]||'application/octet-stream'}).end(data);
  }catch{res.writeHead(404).end()}
}).listen(4310,'127.0.0.1');
