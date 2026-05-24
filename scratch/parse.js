const fs = require('fs');
const path = require('path');
const pdf = require('pdf-parse');

const pdfPath = path.resolve(__dirname, '../xy1-rulebook-es.pdf');
const txtPath = path.resolve(__dirname, 'xy1-rulebook-es.txt');

console.log('Reading PDF from:', pdfPath);

if (!fs.existsSync(pdfPath)) {
  console.error('Error: PDF file does not exist at', pdfPath);
  process.exit(1);
}

const dataBuffer = fs.readFileSync(pdfPath);

pdf(dataBuffer).then(function(data) {
  fs.writeFileSync(txtPath, data.text);
  console.log('Successfully extracted PDF text to:', txtPath);
  console.log('Number of pages parsed:', data.numpages);
}).catch(err => {
  console.error('Failed to parse PDF:', err);
  process.exit(1);
});
