using System;
using System.IO;
using System.Drawing;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;
public class FramePreview {
 public static void Render(string input,string texture,string output,double cx,double cy,double cz){
 int W=1200,H=1100; double scale=44;
 double len=Math.Sqrt(cx*cx+cy*cy+cz*cz);cx/=len;cy/=len;cz/=len;
 double rx=-cz,rz=cx;len=Math.Sqrt(rx*rx+rz*rz);rx/=len;rz/=len;
 double ux=-cy*rz,uy=cz*rx-cx*rz,uz=cy*rx;ux=-ux;uy=-uy;uz=-uz;
 // up = right cross camera
 ux=-rz*cy;uy=rz*cx-rx*cz;uz=rx*cy;
 float[] depth=new float[W*H];byte[] pixels=new byte[W*H*4];
 for(int i=0;i<depth.Length;i++){depth[i]=-1000;int yy=i/W;byte b=(byte)(245-yy*15/H);pixels[i*4]=b;pixels[i*4+1]=b;pixels[i*4+2]=b;pixels[i*4+3]=255;}
 Bitmap atlas=new Bitmap(texture);Color[] tex=new Color[atlas.Width*atlas.Height];for(int y=0;y<atlas.Height;y++)for(int x=0;x<atlas.Width;x++)tex[y*atlas.Width+x]=atlas.GetPixel(x,y);
 using(BinaryReader reader=new BinaryReader(File.OpenRead(input))){
 while(reader.BaseStream.Position<reader.BaseStream.Length){
 double[,] v=new double[3,8];for(int i=0;i<3;i++)for(int j=0;j<8;j++)v[i,j]=reader.ReadSingle();
 double[] X=new double[3],Y=new double[3],Z=new double[3];for(int i=0;i<3;i++){double x=v[i,0]-8,y=v[i,1]-7.7,z=v[i,2]-8;X[i]=W*.5+scale*(x*rx+z*rz);Y[i]=H*.52-scale*(x*ux+y*uy+z*uz);Z[i]=x*cx+y*cy+z*cz;}
 double det=(Y[1]-Y[2])*(X[0]-X[2])+(X[2]-X[1])*(Y[0]-Y[2]);if(Math.Abs(det)<.00001)continue;
 int xmin=Math.Max(0,(int)Math.Floor(Math.Min(X[0],Math.Min(X[1],X[2])))),xmax=Math.Min(W-1,(int)Math.Ceiling(Math.Max(X[0],Math.Max(X[1],X[2]))));
 int ymin=Math.Max(0,(int)Math.Floor(Math.Min(Y[0],Math.Min(Y[1],Y[2])))),ymax=Math.Min(H-1,(int)Math.Ceiling(Math.Max(Y[0],Math.Max(Y[1],Y[2]))));
 for(int y=ymin;y<=ymax;y++)for(int x=xmin;x<=xmax;x++){
 double a=((Y[1]-Y[2])*(x+.5-X[2])+(X[2]-X[1])*(y+.5-Y[2]))/det,b=((Y[2]-Y[0])*(x+.5-X[2])+(X[0]-X[2])*(y+.5-Y[2]))/det,c=1-a-b;
 if(a<0||b<0||c<0)continue;double z=a*Z[0]+b*Z[1]+c*Z[2];int index=y*W+x;if(z<=depth[index])continue;depth[index]=(float)z;
 double u=a*v[0,3]+b*v[1,3]+c*v[2,3],vv=a*v[0,4]+b*v[1,4]+c*v[2,4];int tx=Math.Max(0,Math.Min(atlas.Width-1,(int)u)),ty=Math.Max(0,Math.Min(atlas.Height-1,(int)vv));Color col=tex[ty*atlas.Width+tx];
 double nx=a*v[0,5]+b*v[1,5]+c*v[2,5],ny=a*v[0,6]+b*v[1,6]+c*v[2,6],nz=a*v[0,7]+b*v[1,7]+c*v[2,7];double nl=Math.Sqrt(nx*nx+ny*ny+nz*nz);double light=.62+.48*Math.Max(0,(-.35*nx+.8*ny-.48*nz)/nl);
 int p=index*4;pixels[p]=(byte)Math.Min(255,col.B*light);pixels[p+1]=(byte)Math.Min(255,col.G*light);pixels[p+2]=(byte)Math.Min(255,col.R*light);
 }
 }
 }
 Bitmap bmp=new Bitmap(W,H,PixelFormat.Format32bppArgb);var data=bmp.LockBits(new Rectangle(0,0,W,H),ImageLockMode.WriteOnly,PixelFormat.Format32bppArgb);Marshal.Copy(pixels,0,data.Scan0,pixels.Length);bmp.UnlockBits(data);bmp.Save(output,ImageFormat.Png);bmp.Dispose();atlas.Dispose();
 }
}
